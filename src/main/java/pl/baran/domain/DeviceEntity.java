package pl.baran.domain;

import io.micronaut.data.annotation.MappedEntity;

import java.time.Instant;

@MappedEntity
public class DeviceEntity {

    private String deviceId;

    private Instant registeredAt;

    public DeviceEntity(){

    }

    public DeviceEntity(String deviceId) {
        this.deviceId = deviceId;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    public Instant getRegisteredAt() {
        return registeredAt;
    }

    public void setRegisteredAt(Instant registeredAt) {
        this.registeredAt = registeredAt;
    }
}
