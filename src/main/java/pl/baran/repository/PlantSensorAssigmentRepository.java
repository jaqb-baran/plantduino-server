package pl.baran.repository;

import io.micronaut.data.annotation.Join;
import io.micronaut.data.jdbc.annotation.JdbcRepository;
import io.micronaut.data.model.query.builder.sql.Dialect;
import io.micronaut.data.repository.CrudRepository;
import pl.baran.domain.entity.PlantSensorAssignmentEntity;

import java.time.Instant;
import java.util.List;

@JdbcRepository(dialect = Dialect.POSTGRES)
public interface PlantSensorAssigmentRepository extends CrudRepository<PlantSensorAssignmentEntity, Long> {

    @Join("plant")
    @Join("sensor")
    @Join("sensor.device")
    List<PlantSensorAssignmentEntity> findByPlantId(Long plantId);

    void deleteByPlantId(Long plantId);

    void updateValidToByPlantIdAndSensorIdAndValidToIsNull(Long plantId, Long sensorId, Instant validTo);
}
