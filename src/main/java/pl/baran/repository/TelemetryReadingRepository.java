package pl.baran.repository;

import io.micronaut.data.annotation.Query;
import io.micronaut.data.jdbc.annotation.JdbcRepository;
import io.micronaut.data.model.query.builder.sql.Dialect;
import io.micronaut.data.repository.CrudRepository;
import pl.baran.domain.dto.LatestPesistedTelemetryReadingDto;
import pl.baran.domain.entity.TelemetryReadingEntity;

import java.util.Collection;
import java.util.List;

@JdbcRepository(dialect = Dialect.POSTGRES)
public interface TelemetryReadingRepository extends CrudRepository<TelemetryReadingEntity, Long> {

    @Query("""
            SELECT reading.sensor_id AS sensor_id, reading.reading_value AS reading_value, reading.recorded_at AS recorded_at
            FROM telemetry_readings reading
            WHERE reading.sensor_id IN (:sensorIds)
              AND reading.recorded_at = (SELECT MAX(max_used_reading.recorded_at) FROM telemetry_readings max_used_reading WHERE max_used_reading.sensor_id = reading.sensor_id)
            """)
    List<LatestPesistedTelemetryReadingDto> findLatestReadingsBySensorIds(Collection<Long> sensorIds);
}
