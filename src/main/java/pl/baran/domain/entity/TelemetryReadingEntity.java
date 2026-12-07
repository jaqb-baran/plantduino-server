package pl.baran.domain.entity;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.annotation.*;

import java.time.Instant;

@MappedEntity("telemetry_readings")
public class TelemetryReadingEntity {

    @Nullable
    @Id
    @GeneratedValue(GeneratedValue.Type.AUTO)
    private Long id;

    @Relation(Relation.Kind.MANY_TO_ONE)
    @MappedProperty("sensor_id")
    private SensorEntity sensor;

    @MappedProperty("reading_value")
    private Double readingValue;

    @MappedProperty("recorded_at")
    private Instant recordedAt;

    public TelemetryReadingEntity() {
    }

    public TelemetryReadingEntity(SensorEntity sensor, Double readingValue, Instant recordedAt) {
        this.sensor = sensor;
        this.readingValue = readingValue;
        this.recordedAt = recordedAt;
    }

    public @Nullable Long getId() {
        return id;
    }

    public void setId(@Nullable Long id) {
        this.id = id;
    }

    public SensorEntity getSensor() {
        return sensor;
    }

    public void setSensor(SensorEntity sensor) {
        this.sensor = sensor;
    }

    public Double getReadingValue() {
        return readingValue;
    }

    public void setReadingValue(Double readingValue) {
        this.readingValue = readingValue;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(Instant recordedAt) {
        this.recordedAt = recordedAt;
    }
}
