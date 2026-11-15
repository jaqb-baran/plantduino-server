package pl.baran.domain.entity;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.annotation.*;
import io.micronaut.data.model.DataType;
import pl.baran.domain.shared.SensorType;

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

        @MappedProperty(value = "sensor_type", type = DataType.STRING)
        SensorType sensorType,

        @Nullable @DateCreated @MappedProperty("first_seen_at")
        Instant firstSeenAt
) {

    public SensorEntity(DeviceEntity device, String sensorKey, SensorType sensorType) {
        this(null, sensorKey, device, sensorType, null);
    }

    public SensorEntity withSensorType(SensorType sensorType) {
        return new SensorEntity(id, sensorKey, device, sensorType, firstSeenAt);
    }
}
