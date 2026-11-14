package pl.baran.domain;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.annotation.*;

import java.time.Instant;

@MappedEntity("sensors")
public record SensorEntity(
        @Nullable @Id @GeneratedValue(GeneratedValue.Type.AUTO)
        Long id,

        @MappedProperty("sensor_key")
        String sensorKey,

        @Relation(Relation.Kind.MANY_TO_ONE)
        @MappedProperty("device_id")
        DeviceEntity device,

        @MappedProperty("sensor_type")
        String sensorType,

        @Nullable @DateCreated @MappedProperty("first_seen_at")
        Instant firstSeenAt
) {

    public SensorEntity(DeviceEntity device, String sensorKey, String sensorType) {
        this(null, sensorKey, device, sensorType, null);
    }

    public SensorEntity withSensorType(String sensorType) {
        return new SensorEntity(id, sensorKey, device, sensorType, firstSeenAt);
    }
}
