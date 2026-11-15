package pl.baran.domain.entity;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.annotation.*;

import java.time.Instant;

@MappedEntity("telemetry_readings")
public record TelemetryReadingEntity(
        @Nullable @Id @GeneratedValue(GeneratedValue.Type.AUTO)
        Long id,

        @Relation(Relation.Kind.MANY_TO_ONE)
        @MappedProperty("sensor_id")
        SensorEntity sensor,

        @MappedProperty("reading_value")
        Double readingValue,

        @MappedProperty("recorded_at")
        Instant recordedAt
) {

    public TelemetryReadingEntity(SensorEntity sensor, Double readingValue, Instant recordedAt) {
        this(null, sensor, readingValue, recordedAt);
    }
}
