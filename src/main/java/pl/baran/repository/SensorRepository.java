package pl.baran.repository;

import io.micronaut.data.annotation.Join;
import io.micronaut.data.jdbc.annotation.JdbcRepository;
import io.micronaut.data.model.query.builder.sql.Dialect;
import io.micronaut.data.repository.CrudRepository;
import jakarta.validation.constraints.NotNull;
import org.jspecify.annotations.NonNull;
import pl.baran.domain.entity.DeviceEntity;
import pl.baran.domain.entity.SensorEntity;

import java.util.List;
import java.util.Optional;

@JdbcRepository(dialect = Dialect.POSTGRES)
public interface SensorRepository extends CrudRepository<SensorEntity, Long> {

    @Override
    @Join("device")
    Optional<SensorEntity> findById(@NonNull Long id);

    @Join("device")
    Optional<SensorEntity> findByDeviceAndSensorKey(DeviceEntity device, String sensorKey);

    List<SensorEntity> findByDevice(DeviceEntity device);
}
