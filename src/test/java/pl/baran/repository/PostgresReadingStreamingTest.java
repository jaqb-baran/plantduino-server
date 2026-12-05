package pl.baran.repository;

import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import io.micronaut.test.support.TestPropertyProvider;
import io.micronaut.transaction.TransactionOperations;
import jakarta.inject.Inject;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import pl.baran.controller.dto.res.ChartPointResponse;
import pl.baran.controller.dto.res.ChartResponse;
import pl.baran.domain.dto.SensorReadingPointDto;
import pl.baran.domain.shared.SensorType;
import pl.baran.service.PlantChartService;
import pl.baran.service.chart.ClosestReadingMatchingStrategy;
import pl.baran.service.chart.TimeSlots;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Proves on a real PostgreSQL that the streamed readings query is read in batches through a cursor
 * instead of being loaded into memory at once. H2 (used by the other tests) cannot show that.
 * <p>
 * Skipped unless {@code POSTGRES_STREAMING_TEST_URL} is set. It needs an empty, disposable database (Flyway migrates it)
 * and inserts a million rows, which it removes afterwards. For example:
 * <pre>
 * docker run -d --rm --name plantduino-streaming-test -e POSTGRES_DB=test -e POSTGRES_USER=test -e POSTGRES_PASSWORD=test -p 55432:5432 postgres:17
 *
 * POSTGRES_STREAMING_TEST_URL=jdbc:postgresql://localhost:55432/test \
 * POSTGRES_STREAMING_TEST_USER=test POSTGRES_STREAMING_TEST_PASSWORD=test \
 * mvn test -Dtest=PostgresReadingStreamingTest
 *
 * docker stop plantduino-streaming-test
 * </pre>
 */
@EnabledIfEnvironmentVariable(named = PostgresReadingStreamingTest.URL_VARIABLE, matches = ".+")
@MicronautTest(environments = "test", transactional = false)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PostgresReadingStreamingTest implements TestPropertyProvider {

    static final String URL_VARIABLE = "POSTGRES_STREAMING_TEST_URL";

    private static final int READINGS = 1_000_000;
    private static final int SAMPLE_EVERY = 100_000;
    private static final int MEGABYTE = 1024 * 1024;
    private static final String SEED_KEY = "streaming-test";
    private static final Instant FROM = Instant.parse("2019-01-01T00:00:00Z");
    private static final Instant TO = Instant.parse("2030-01-01T00:00:00Z");

    @Inject
    TelemetryReadingRepository repository;

    @Inject
    PlantChartService chartService;

    @Inject
    TransactionOperations<Connection> transactions;

    private long plantId;

    @Override
    public Map<String, String> getProperties() {
        return Map.of(
                "datasources.default.url", System.getenv(URL_VARIABLE),
                "datasources.default.username", System.getenv().getOrDefault("POSTGRES_STREAMING_TEST_USER", "test"),
                "datasources.default.password", System.getenv().getOrDefault("POSTGRES_STREAMING_TEST_PASSWORD", "test"),
                "datasources.default.driver-class-name", "org.postgresql.Driver",
                "datasources.default.dialect", "POSTGRES",
                "datasources.default.schema-generate", "NONE",
                "flyway.datasources.default.enabled", "true");
    }

    @BeforeAll
    void seed() {
        plantId = transactions.executeWrite(status -> {
            try (Statement statement = status.getConnection().createStatement()) {
                statement.execute("INSERT INTO devices(device_key) VALUES ('" + SEED_KEY + "')");
                statement.execute("INSERT INTO sensors(sensor_key, device_id, sensor_type) "
                        + "SELECT '" + SEED_KEY + "', id, 'TEMPERATURE' FROM devices WHERE device_key = '" + SEED_KEY + "'");
                statement.execute("INSERT INTO plants(name) VALUES ('" + SEED_KEY + "')");
                statement.execute("INSERT INTO plant_sensor_assignments(plant_id, sensor_id, valid_from) "
                        + "SELECT plant.id, sensor.id, timestamptz '2000-01-01' "
                        + "FROM plants plant, sensors sensor WHERE plant.name = '" + SEED_KEY + "' AND sensor.sensor_key = '" + SEED_KEY + "'");
                statement.execute("INSERT INTO telemetry_readings(sensor_id, reading_value, recorded_at) "
                        + "SELECT sensor.id, series.i::text, timestamptz '2020-01-01' + series.i * interval '1 second' "
                        + "FROM sensors sensor, generate_series(1, " + READINGS + ") series(i) WHERE sensor.sensor_key = '" + SEED_KEY + "'");
                try (ResultSet resultSet = statement.executeQuery("SELECT id FROM plants WHERE name = '" + SEED_KEY + "'")) {
                    resultSet.next();
                    return resultSet.getLong(1);
                }
            } catch (SQLException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    @AfterAll
    void cleanUp() {
        transactions.executeWrite(status -> {
            try (Statement statement = status.getConnection().createStatement()) {
                statement.execute("DELETE FROM telemetry_readings WHERE sensor_id IN (SELECT id FROM sensors WHERE sensor_key = '" + SEED_KEY + "')");
                statement.execute("DELETE FROM plant_sensor_assignments WHERE plant_id IN (SELECT id FROM plants WHERE name = '" + SEED_KEY + "')");
                statement.execute("DELETE FROM sensors WHERE sensor_key = '" + SEED_KEY + "'");
                statement.execute("DELETE FROM devices WHERE device_key = '" + SEED_KEY + "'");
                statement.execute("DELETE FROM plants WHERE name = '" + SEED_KEY + "'");
                return null;
            } catch (SQLException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    @Test
    void streamedQuery_readsInBatchesInsteadOfLoadingAllRows() {
        long baseline = usedHeapMb();

        List<SensorReadingPointDto> all = repository.findPlantReadingsBySensorType(plantId, SensorType.TEMPERATURE.name(), FROM, TO);
        long listHeapMb = usedHeapMb() - baseline;
        assertEquals(READINGS, all.size());
        all = null;

        long streamPeakHeapMb = transactions.executeRead(status -> peakHeapWhileStreamingMb(baseline));

        assertTrue(streamPeakHeapMb < listHeapMb / 4,
                "streaming held " + streamPeakHeapMb + " MB, loading the list held " + listHeapMb + " MB");
    }

    @Test
    void chart_isTheSameAsTheOneBuiltFromTheWholeList() {
        List<SensorReadingPointDto> all = repository.findPlantReadingsBySensorType(plantId, SensorType.TEMPERATURE.name(), FROM, TO);
        List<ChartPointResponse> expected = new ClosestReadingMatchingStrategy().match(TimeSlots.generate(FROM, TO, 1000), all).stream()
                .map(reading -> new ChartPointResponse(reading.recordedAt(), reading.readingValue()))
                .toList();

        ChartResponse chart = chartService.getChart(plantId, SensorType.TEMPERATURE, FROM, TO, 1000, null);

        assertTrue(chart.points().size() > 1);
        assertEquals(expected, chart.points());
    }

    private long peakHeapWhileStreamingMb(long baseline) {
        long peak = 0;
        long count = 0;
        try (Stream<SensorReadingPointDto> stream = repository.streamPlantReadingsBySensorType(plantId, SensorType.TEMPERATURE.name(), FROM, TO)) {
            for (Iterator<SensorReadingPointDto> readings = stream.iterator(); readings.hasNext(); readings.next()) {
                if (++count % SAMPLE_EVERY == 0) {
                    peak = Math.max(peak, usedHeapMb() - baseline);
                }
            }
        }
        assertEquals(READINGS, count);
        return peak;
    }

    private static long usedHeapMb() {
        System.gc();
        Runtime runtime = Runtime.getRuntime();
        return (runtime.totalMemory() - runtime.freeMemory()) / MEGABYTE;
    }
}
