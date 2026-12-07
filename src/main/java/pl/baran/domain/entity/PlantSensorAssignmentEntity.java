package pl.baran.domain.entity;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.annotation.*;

import java.time.Instant;

@MappedEntity("plant_sensor_assignments")
public class PlantSensorAssignmentEntity {

    @Nullable
    @Id
    @GeneratedValue(GeneratedValue.Type.AUTO)
    private Long id;

    @Relation(Relation.Kind.MANY_TO_ONE)
    @MappedProperty("plant_id")
    private PlantEntity plant;

    @Relation(Relation.Kind.MANY_TO_ONE)
    @MappedProperty("sensor_id")
    private SensorEntity sensor;

    @MappedProperty("valid_from")
    private Instant validFrom;

    @Nullable
    @MappedProperty("valid_to")
    private Instant validTo;

    public PlantSensorAssignmentEntity() {
    }

    public PlantSensorAssignmentEntity(PlantEntity plant, SensorEntity sensor, Instant validFrom, @Nullable Instant validTo) {
        this.plant = plant;
        this.sensor = sensor;
        this.validFrom = validFrom;
        this.validTo = validTo;
    }

    public @Nullable Long getId() {
        return id;
    }

    public void setId(@Nullable Long id) {
        this.id = id;
    }

    public PlantEntity getPlant() {
        return plant;
    }

    public void setPlant(PlantEntity plant) {
        this.plant = plant;
    }

    public SensorEntity getSensor() {
        return sensor;
    }

    public void setSensor(SensorEntity sensor) {
        this.sensor = sensor;
    }

    public Instant getValidFrom() {
        return validFrom;
    }

    public void setValidFrom(Instant validFrom) {
        this.validFrom = validFrom;
    }

    public @Nullable Instant getValidTo() {
        return validTo;
    }

    public void setValidTo(@Nullable Instant validTo) {
        this.validTo = validTo;
    }
}
