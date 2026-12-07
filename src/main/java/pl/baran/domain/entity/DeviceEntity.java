package pl.baran.domain.entity;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.annotation.*;

import java.time.Instant;

@MappedEntity("devices")
public class DeviceEntity {

    @Nullable
    @Id
    @GeneratedValue(GeneratedValue.Type.AUTO)
    private Long id;

    @MappedProperty("device_key")
    private String deviceKey;

    @Nullable
    @DateCreated
    @MappedProperty("registered_at")
    private Instant registeredAt;

    public DeviceEntity() {
    }

    public DeviceEntity(String deviceKey) {
        this.deviceKey = deviceKey;
    }

    public @Nullable Long getId() {
        return id;
    }

    public void setId(@Nullable Long id) {
        this.id = id;
    }

    public String getDeviceKey() {
        return deviceKey;
    }

    public void setDeviceKey(String deviceKey) {
        this.deviceKey = deviceKey;
    }

    public @Nullable Instant getRegisteredAt() {
        return registeredAt;
    }

    public void setRegisteredAt(@Nullable Instant registeredAt) {
        this.registeredAt = registeredAt;
    }
}
