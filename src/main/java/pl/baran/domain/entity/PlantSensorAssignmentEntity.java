package pl.baran.domain.entity;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.annotation.*;

import java.time.Instant;

@MappedEntity("plant_sensor_assignments")
public record PlantSensorAssignmentEntity(
        @Nullable @Id @GeneratedValue(GeneratedValue.Type.AUTO)
        Long id,

        @Relation(Relation.Kind.MANY_TO_ONE)
        @MappedProperty("plant_id")
        PlantEntity plant,

        @Relation(Relation.Kind.MANY_TO_ONE)
        @MappedProperty("sensor_id")
        SensorEntity sensor,

        @MappedProperty("valid_from")
        Instant validFrom,

        @Nullable @MappedProperty("valid_to")
        Instant validTo
) {

    public PlantSensorAssignmentEntity(PlantEntity plant, SensorEntity sensor, Instant validFrom, @Nullable Instant validTo) {
        this(null, plant, sensor, validFrom, validTo);
    }
}
