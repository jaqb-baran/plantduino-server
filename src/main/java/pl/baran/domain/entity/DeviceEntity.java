package pl.baran.domain.entity;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.annotation.*;

import java.time.Instant;

@MappedEntity("devices")
public record DeviceEntity(
        @Nullable @Id @GeneratedValue(GeneratedValue.Type.AUTO)
        Long id,

        @MappedProperty("device_key")
        String deviceKey,

        @Nullable @DateCreated @MappedProperty("registered_at")
        Instant registeredAt
) {

    public DeviceEntity(String deviceKey) {
        this(null, deviceKey, null);
    }
}
