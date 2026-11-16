package pl.baran.service;

import io.micronaut.data.annotation.Join;
import io.micronaut.data.jdbc.annotation.JdbcRepository;
import io.micronaut.data.model.query.builder.sql.Dialect;
import io.micronaut.data.repository.GenericRepository;
import pl.baran.domain.entity.PlantEntity;
import pl.baran.domain.entity.PlantSensorAssignmentEntity;
import pl.baran.domain.entity.SensorEntity;

import java.util.List;

@JdbcRepository(dialect = Dialect.POSTGRES)
interface TestAssignmentRepository extends GenericRepository<PlantSensorAssignmentEntity, Long> {

    @Join("plant")
    @Join("sensor")
    @Join("sensor.device")
    List<PlantSensorAssignmentEntity> findByPlantAndSensorOrderById(PlantEntity plant, SensorEntity sensor);
}
