package pl.baran.domain;

import io.micronaut.data.annotation.*;

import java.time.Instant;

@MappedEntity
public class SensorEntity {

    @Id
    @GeneratedValue(GeneratedValue.Type.AUTO)
    private Long id;

    @MappedProperty("device_id")
    private String deviceId;

    @MappedProperty("sensor_id")
    private String sensorId;

    @MappedProperty("sensor_type")
    private String sensorType;

    @DateCreated
    @MappedProperty("first_seen_at")
    private Instant firstSeenAt;

    public SensorEntity() {

    }

    public SensorEntity(String deviceId, String sensorId, String sensorType) {
        this.deviceId = deviceId;
        this.sensorId = sensorId;
        this.sensorType = sensorType;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    public String getSensorId() {
        return sensorId;
    }

    public void setSensorId(String sensorId) {
        this.sensorId = sensorId;
    }

    public String getSensorType() {
        return sensorType;
    }

    public void setSensorType(String sensorType) {
        this.sensorType = sensorType;
    }

    public Instant getFirstSeenAt() {
        return firstSeenAt;
    }

    public void setFirstSeenAt(Instant firstSeenAt) {
        this.firstSeenAt = firstSeenAt;
    }
}