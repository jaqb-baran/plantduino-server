package pl.baran.repository;

import io.micronaut.data.jdbc.annotation.JdbcRepository;
import io.micronaut.data.model.query.builder.sql.Dialect;
import io.micronaut.data.repository.CrudRepository;
import pl.baran.domain.SensorEntity;

import java.util.Optional;

@JdbcRepository(dialect = Dialect.POSTGRES)
public interface SensorRepository extends CrudRepository<SensorEntity, Long> {

    boolean existsByDeviceIdAndSensorId(String deviceId, String sensorId);

    Optional<SensorEntity> findByDeviceIdAndSensorId(String deviceId, String sensorId);

}
