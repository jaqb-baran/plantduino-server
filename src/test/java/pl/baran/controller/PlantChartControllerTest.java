package pl.baran.controller;

import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.client.BlockingHttpClient;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.http.client.exceptions.HttpClientResponseException;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.baran.controller.dto.res.ChartPointResponse;
import pl.baran.controller.dto.res.ChartResponse;
import pl.baran.domain.entity.DeviceEntity;
import pl.baran.domain.entity.PlantEntity;
import pl.baran.domain.entity.PlantSensorAssignmentEntity;
import pl.baran.domain.entity.SensorEntity;
import pl.baran.domain.entity.TelemetryReadingEntity;
import pl.baran.domain.shared.SensorType;
import pl.baran.repository.DeviceRepository;
import pl.baran.repository.PlantRepository;
import pl.baran.repository.PlantSensorAssigmentRepository;
import pl.baran.repository.SensorRepository;
import pl.baran.repository.TelemetryReadingRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@MicronautTest(environments = "test", transactional = false)
class PlantChartControllerTest {

    private static final AtomicInteger SEQUENCE = new AtomicInteger();
    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    @Inject
    @Client("/")
    HttpClient httpClient;

    @Inject
    DeviceRepository deviceRepository;

    @Inject
    SensorRepository sensorRepository;

    @Inject
    PlantRepository plantRepository;

    @Inject
    PlantSensorAssigmentRepository assignmentRepository;

    @Inject
    TelemetryReadingRepository telemetryReadingRepository;

    BlockingHttpClient client;
    PlantEntity plant;

    @BeforeEach
    void setUp() {
        client = httpClient.toBlocking();
        plant = plantRepository.save(new PlantEntity("chart-plant-" + SEQUENCE.incrementAndGet()));
    }

    @Test
    void getChart_matchesTimeSlotsWithClosestRealReadings() {
        //given
        SensorEntity sensor = assignedSensor(SensorType.TEMPERATURE, T0.minusSeconds(1000), null);
        saveReadings(sensor, 0, 10, 100);

        //when
        ChartResponse chart = getChart(T0, T0.plusSeconds(100), 3, SensorType.TEMPERATURE);

        //then
        assertEquals(50_000, chart.periodMillis());
        assertEquals(List.of(0.0, 50.0, 100.0), values(chart));
        assertEquals(List.of(T0, T0.plusSeconds(50), T0.plusSeconds(100)), recordedAt(chart));
    }

    @Test
    void getChart_picksReadingNearestToSlotWhenNoneMatchesExactly() {
        //given
        SensorEntity sensor = assignedSensor(SensorType.TEMPERATURE, T0.minusSeconds(1000), null);
        saveReading(sensor, 1.0, 4);
        saveReading(sensor, 2.0, 40);
        saveReading(sensor, 3.0, 58);
        saveReading(sensor, 4.0, 97);

        //when
        ChartResponse chart = getChart(T0, T0.plusSeconds(100), 3, SensorType.TEMPERATURE);

        //then
        assertEquals(List.of(1.0, 3.0, 4.0), values(chart));
    }

    @Test
    void getChart_denseDataIsDownsampledToRequestedNumberOfPoints() {
        //given
        SensorEntity sensor = assignedSensor(SensorType.TEMPERATURE, T0.minusSeconds(1000), null);
        saveReadings(sensor, 0, 1, 100);

        //when
        ChartResponse chart = getChart(T0, T0.plusSeconds(100), 11, SensorType.TEMPERATURE);

        //then
        assertEquals(List.of(0.0, 10.0, 20.0, 30.0, 40.0, 50.0, 60.0, 70.0, 80.0, 90.0, 100.0), values(chart));
    }

    @Test
    void getChart_neverReturnsMorePointsThanRequested() {
        //given
        SensorEntity sensor = assignedSensor(SensorType.TEMPERATURE, T0.minusSeconds(1000), null);
        saveReadings(sensor, 0, 1, 100);

        //when
        ChartResponse chart = getChart(T0, T0.plusSeconds(100), 7, SensorType.TEMPERATURE);

        //then
        assertEquals(7, chart.points().size());
    }

    @Test
    void getChart_requestedResolutionHigherThanAvailable_includesEmptySlots() {
        //given
        SensorEntity sensor = assignedSensor(SensorType.TEMPERATURE, T0.minusSeconds(1000), null);
        saveReadings(sensor, 0, 25, 100);

        //when
        ChartResponse chart = getChart(T0, T0.plusSeconds(100), 5000, SensorType.TEMPERATURE);

        //then
        assertEquals(5000, chart.points().size());
        assertEquals(List.of(0.0, 25.0, 50.0, 75.0, 100.0), nonNullValues(chart));
        assertEquals(T0, chart.points().getFirst().recordedAt());
        assertEquals(T0.plusSeconds(100), chart.points().getLast().recordedAt());
    }

    @Test
    void getChart_singleReadingRequested_returnsOnePoint() {
        //given
        SensorEntity sensor = assignedSensor(SensorType.TEMPERATURE, T0.minusSeconds(1000), null);
        saveReadings(sensor, 0, 10, 100);

        //when
        ChartResponse chart = getChart(T0, T0.plusSeconds(100), 1, SensorType.TEMPERATURE);

        //then
        assertEquals(List.of(0.0), values(chart));
    }

    @Test
    void getChart_withoutStop_usesNowAsTheEndOfRange() {
        //given
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        SensorEntity sensor = assignedSensor(SensorType.TEMPERATURE, now.minusSeconds(1000), null);
        saveReading(sensor, 1.0, now.minusSeconds(100));
        saveReading(sensor, 2.0, now.minusSeconds(1));

        //when
        ChartResponse chart = get(chartUri(now.minusSeconds(200), null, 10, "temperature"), ChartResponse.class);

        //then
        assertEquals(List.of(1.0, 2.0), nonNullValues(chart));
        assertFalse(chart.stop().isBefore(now));
    }

    @Test
    void getChart_ignoresReadingsOutsideRequestedRange() {
        //given
        SensorEntity sensor = assignedSensor(SensorType.TEMPERATURE, T0.minusSeconds(1000), null);
        saveReadings(sensor, -50, 10, 150);

        //when
        ChartResponse chart = getChart(T0, T0.plusSeconds(100), 1000, SensorType.TEMPERATURE);

        //then
        assertEquals(1000, chart.points().size());
        assertEquals(11, nonNullValues(chart).size());
        assertEquals(T0, chart.points().getFirst().recordedAt());
        assertEquals(T0.plusSeconds(100), chart.points().getLast().recordedAt());
    }

    @Test
    void getChart_returnsOnlyReadingsOfRequestedSensorType() {
        //given
        SensorEntity temperature = assignedSensor(SensorType.TEMPERATURE, T0.minusSeconds(1000), null);
        SensorEntity humidity = assignedSensor(SensorType.HUMIDITY, T0.minusSeconds(1000), null);
        saveReading(temperature, 21.5, 10);
        saveReading(humidity, 60.0, 20);

        //when
        ChartResponse chart = getChart(T0, T0.plusSeconds(100), 100, SensorType.HUMIDITY);

        //then
        assertEquals(SensorType.HUMIDITY, chart.sensorType());
        assertEquals(List.of(60.0), nonNullValues(chart));
    }

    @Test
    void getChart_returnsOnlyReadingsOfSensorsAssignedToTheRequestedPlant() {
        //given
        SensorEntity mine = assignedSensor(SensorType.TEMPERATURE, T0.minusSeconds(1000), null);
        PlantEntity otherPlant = plantRepository.save(new PlantEntity("chart-other-plant-" + SEQUENCE.incrementAndGet()));
        SensorEntity theirs = sensor(SensorType.TEMPERATURE);
        assignmentRepository.save(new PlantSensorAssignmentEntity(otherPlant, theirs, T0.minusSeconds(1000), null));
        SensorEntity unassigned = sensor(SensorType.TEMPERATURE);
        saveReading(mine, 1.0, 10);
        saveReading(theirs, 2.0, 20);
        saveReading(unassigned, 3.0, 30);

        //when
        ChartResponse chart = getChart(T0, T0.plusSeconds(100), 100, SensorType.TEMPERATURE);

        //then
        assertEquals(List.of(1.0), nonNullValues(chart));
    }

    @Test
    void getChart_mergesReadingsOfAllSensorsOfThatTypeAssignedToPlant() {
        //given
        SensorEntity first = assignedSensor(SensorType.TEMPERATURE, T0.minusSeconds(1000), null);
        SensorEntity second = assignedSensor(SensorType.TEMPERATURE, T0.minusSeconds(1000), null);
        saveReading(first, 1.0, 10);
        saveReading(second, 2.0, 20);
        saveReading(first, 3.0, 30);

        //when
        ChartResponse chart = getChart(T0, T0.plusSeconds(100), 100, SensorType.TEMPERATURE);

        //then
        assertEquals(List.of(1.0, 2.0, 3.0), nonNullValues(chart));
    }

    @Test
    void getChart_ignoresReadingsRecordedOutsideOfAssignmentPeriod() {
        //given
        SensorEntity sensor = assignedSensor(SensorType.TEMPERATURE, T0.plusSeconds(20), T0.plusSeconds(60));
        saveReading(sensor, 1.0, 10);
        saveReading(sensor, 2.0, 20);
        saveReading(sensor, 3.0, 59);
        saveReading(sensor, 4.0, 60);
        saveReading(sensor, 5.0, 70);

        //when
        ChartResponse chart = getChart(T0, T0.plusSeconds(100), 100, SensorType.TEMPERATURE);

        //then
        assertEquals(List.of(2.0, 3.0), nonNullValues(chart));
    }

    @Test
    void getChart_noReadings_returnsNullPointsForTheWholeRange() {
        //given
        assignedSensor(SensorType.TEMPERATURE, T0.minusSeconds(1000), null);

        //when
        ChartResponse chart = getChart(T0, T0.plusSeconds(100), 10, SensorType.TEMPERATURE);

        //then
        assertEquals(plant.getId(), chart.plantId());
        assertEquals(10, chart.points().size());
        assertTrue(values(chart).stream().allMatch(Objects::isNull));
        assertEquals(T0, chart.points().getFirst().recordedAt());
        assertEquals(T0.plusSeconds(100), chart.points().getLast().recordedAt());
    }

    @Test
    void getChart_sparseReadings_includeNullValuesAtBothEndsAndInTheMiddle() {
        SensorEntity sensor = assignedSensor(SensorType.TEMPERATURE, T0.minusSeconds(1000), null);
        saveReading(sensor, 2.0, 10);
        saveReading(sensor, 6.0, 30);
        String uri = chartUri(T0, T0.plusSeconds(40), 5, "TEMPERATURE");

        for (String strategy : List.of("closest", "mean")) {
            ChartResponse chart = get(uri + "&strategy=" + strategy, ChartResponse.class);
            assertEquals(Arrays.asList(null, 2.0, null, 6.0, null), values(chart));
            assertEquals(List.of(T0, T0.plusSeconds(10), T0.plusSeconds(20),
                    T0.plusSeconds(30), T0.plusSeconds(40)), recordedAt(chart));
            assertTrue(get(uri + "&strategy=" + strategy, String.class).contains("\"value\":null"));
        }
    }

    @Test
    void getChart_explicitClosestStrategy_behavesLikeDefault() {
        //given
        SensorEntity sensor = assignedSensor(SensorType.TEMPERATURE, T0.minusSeconds(1000), null);
        saveReadings(sensor, 0, 10, 100);

        //when
        ChartResponse chart = get(chartUri(T0, T0.plusSeconds(100), 3, "TEMPERATURE") + "&strategy=closest", ChartResponse.class);

        //then
        assertEquals(List.of(0.0, 50.0, 100.0), values(chart));
    }

    @Test
    void getChart_unknownPlant_returnsNotFound() {
        assertStatus(HttpStatus.NOT_FOUND, "/api/plant/-1/chart?sensorType=TEMPERATURE&start=0&stop=1000&maxReadings=10");
    }

    @Test
    void getChart_startNotBeforeStop_returnsBadRequest() {
        assertStatus(HttpStatus.BAD_REQUEST, chartUri(T0.plusSeconds(10), T0.plusSeconds(10), 10, "TEMPERATURE"));
        assertStatus(HttpStatus.BAD_REQUEST, chartUri(T0.plusSeconds(10), T0, 10, "TEMPERATURE"));
    }

    @Test
    void getChart_invalidMaxReadings_returnsBadRequest() {
        assertStatus(HttpStatus.BAD_REQUEST, chartUri(T0, T0.plusSeconds(10), 0, "TEMPERATURE"));
        assertStatus(HttpStatus.BAD_REQUEST, chartUri(T0, T0.plusSeconds(10), -5, "TEMPERATURE"));
        assertStatus(HttpStatus.BAD_REQUEST, chartUri(T0, T0.plusSeconds(10), 10_001, "TEMPERATURE"));
    }

    @Test
    void getChart_unknownStrategy_returnsBadRequest() {
        assertStatus(HttpStatus.BAD_REQUEST, chartUri(T0, T0.plusSeconds(10), 10, "TEMPERATURE") + "&strategy=nope");
    }

    @Test
    void getChart_invalidOrMissingParameters_returnBadRequest() {
        String base = "/api/plant/" + plant.getId() + "/chart";
        assertStatus(HttpStatus.BAD_REQUEST, base + "?sensorType=NOT_A_TYPE&start=0&stop=10&maxReadings=10");
        assertStatus(HttpStatus.BAD_REQUEST, base + "?start=0&stop=10&maxReadings=10");
        assertStatus(HttpStatus.BAD_REQUEST, base + "?sensorType=TEMPERATURE&stop=10&maxReadings=10");
        assertStatus(HttpStatus.BAD_REQUEST, base + "?sensorType=TEMPERATURE&start=0&stop=10");
        assertStatus(HttpStatus.BAD_REQUEST, base + "?sensorType=TEMPERATURE&start=abc&stop=10&maxReadings=10");
    }

    private ChartResponse getChart(Instant start, Instant stop, int maxReadings, SensorType sensorType) {
        return get(chartUri(start, stop, maxReadings, sensorType.name()), ChartResponse.class);
    }

    private String chartUri(Instant start, Instant stop, int maxReadings, String sensorType) {
        return "/api/plant/" + plant.getId() + "/chart?sensorType=" + sensorType
                + "&start=" + start.toEpochMilli()
                + (stop != null ? "&stop=" + stop.toEpochMilli() : "")
                + "&maxReadings=" + maxReadings;
    }

    private <T> T get(String uri, Class<T> type) {
        return client.retrieve(HttpRequest.GET(uri), type);
    }

    private void assertStatus(HttpStatus expected, String uri) {
        HttpClientResponseException exception = assertThrows(HttpClientResponseException.class,
                () -> client.exchange(HttpRequest.GET(uri)));
        assertEquals(expected, exception.getStatus(), uri);
    }

    private SensorEntity sensor(SensorType sensorType) {
        int id = SEQUENCE.incrementAndGet();
        DeviceEntity device = deviceRepository.save(new DeviceEntity("chart-device-" + id));
        return sensorRepository.save(new SensorEntity(device, "chart-sensor-" + id, sensorType));
    }

    private SensorEntity assignedSensor(SensorType sensorType, Instant validFrom, Instant validTo) {
        SensorEntity sensor = sensor(sensorType);
        assignmentRepository.save(new PlantSensorAssignmentEntity(plant, sensor, validFrom, validTo));
        return sensor;
    }

    private void saveReading(SensorEntity sensor, double value, long secondsFromT0) {
        saveReading(sensor, value, T0.plusSeconds(secondsFromT0));
    }

    private void saveReading(SensorEntity sensor, double value, Instant recordedAt) {
        telemetryReadingRepository.save(new TelemetryReadingEntity(sensor, value, recordedAt));
    }

    /** Saves a reading every {@code stepSeconds}, valued with its offset from T0 in seconds. */
    private void saveReadings(SensorEntity sensor, long fromSeconds, long stepSeconds, long toSeconds) {
        for (long seconds = fromSeconds; seconds <= toSeconds; seconds += stepSeconds) {
            saveReading(sensor, seconds, seconds);
        }
    }

    private static List<Double> values(ChartResponse chart) {
        return chart.points().stream().map(ChartPointResponse::value).toList();
    }

    private static List<Double> nonNullValues(ChartResponse chart) {
        return values(chart).stream().filter(Objects::nonNull).toList();
    }

    private static List<Instant> recordedAt(ChartResponse chart) {
        return chart.points().stream().map(ChartPointResponse::recordedAt).toList();
    }
}
