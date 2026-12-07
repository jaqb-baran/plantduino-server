package pl.baran.domain.entity;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.annotation.*;
import io.micronaut.data.model.DataType;
import pl.baran.domain.shared.SensorType;

import java.time.Instant;

@MappedEntity("sensors")
public class SensorEntity {

    @Nullable
    @Id
    @GeneratedValue(GeneratedValue.Type.AUTO)
    private Long id;

    @MappedProperty("sensor_key")
    private String sensorKey;

    @Relation(Relation.Kind.MANY_TO_ONE)
    @MappedProperty("device_id")
    private DeviceEntity device;

    @MappedProperty(value = "sensor_type", type = DataType.STRING)
    private SensorType sensorType;

    @Nullable
    @DateCreated
    @MappedProperty("first_seen_at")
    private Instant firstSeenAt;

    public SensorEntity() {
    }

    public SensorEntity(DeviceEntity device, String sensorKey, SensorType sensorType) {
        this.device = device;
        this.sensorKey = sensorKey;
        this.sensorType = sensorType;
    }

    public @Nullable Long getId() {
        return id;
    }

    public void setId(@Nullable Long id) {
        this.id = id;
    }

    public String getSensorKey() {
        return sensorKey;
    }

    public void setSensorKey(String sensorKey) {
        this.sensorKey = sensorKey;
    }

    public DeviceEntity getDevice() {
        return device;
    }

    public void setDevice(DeviceEntity device) {
        this.device = device;
    }

    public SensorType getSensorType() {
        return sensorType;
    }

    public void setSensorType(SensorType sensorType) {
        this.sensorType = sensorType;
    }

    public @Nullable Instant getFirstSeenAt() {
        return firstSeenAt;
    }

    public void setFirstSeenAt(@Nullable Instant firstSeenAt) {
        this.firstSeenAt = firstSeenAt;
    }
}
