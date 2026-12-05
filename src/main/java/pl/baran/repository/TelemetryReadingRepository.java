package pl.baran.repository;

import io.micronaut.data.annotation.Fetch;
import io.micronaut.data.annotation.Query;
import io.micronaut.data.jdbc.annotation.JdbcRepository;
import io.micronaut.data.model.query.builder.sql.Dialect;
import io.micronaut.data.repository.CrudRepository;
import pl.baran.domain.dto.LatestPesistedTelemetryReadingDto;
import pl.baran.domain.dto.SensorReadingPointDto;
import pl.baran.domain.entity.TelemetryReadingEntity;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

@JdbcRepository(dialect = Dialect.POSTGRES)
public interface TelemetryReadingRepository extends CrudRepository<TelemetryReadingEntity, Long> {

    @Query("""
            SELECT reading.sensor_id AS sensor_id, reading.reading_value AS reading_value, reading.recorded_at AS recorded_at
            FROM telemetry_readings reading
            WHERE reading.sensor_id IN (:sensorIds)
              AND reading.recorded_at = (SELECT MAX(max_used_reading.recorded_at) FROM telemetry_readings max_used_reading WHERE max_used_reading.sensor_id = reading.sensor_id)
            """)
    List<LatestPesistedTelemetryReadingDto> findLatestReadingsBySensorIds(Collection<Long> sensorIds);

    String PLANT_READINGS_BY_SENSOR_TYPE = """
            SELECT reading.reading_value AS reading_value, reading.recorded_at AS recorded_at
            FROM telemetry_readings reading
            JOIN sensors sensor ON sensor.id = reading.sensor_id
            JOIN plant_sensor_assignments assignment ON assignment.sensor_id = sensor.id
            WHERE assignment.plant_id = :plantId
              AND sensor.sensor_type = :sensorType
              AND reading.recorded_at >= :from
              AND reading.recorded_at <= :to
              AND reading.recorded_at >= assignment.valid_from
              AND (assignment.valid_to IS NULL OR reading.recorded_at < assignment.valid_to)
            ORDER BY reading.recorded_at ASC, reading.id ASC
            """;

    @Query(PLANT_READINGS_BY_SENSOR_TYPE)
    List<SensorReadingPointDto> findPlantReadingsBySensorType(Long plantId, String sensorType, Instant from, Instant to);

    /**
     * Same readings as {@link #findPlantReadingsBySensorType}, but fetched lazily in batches through a database cursor.
     * It needs an open transaction (otherwise everything is loaded at once) and the caller must close the stream.
     */
    @Query(PLANT_READINGS_BY_SENSOR_TYPE)
    @Fetch(Fetch.DEFAULT_FETCH_SIZE)
    Stream<SensorReadingPointDto> streamPlantReadingsBySensorType(Long plantId, String sensorType, Instant from, Instant to);
}
