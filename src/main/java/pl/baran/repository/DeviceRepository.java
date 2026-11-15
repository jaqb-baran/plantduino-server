package pl.baran.repository;

import io.micronaut.data.jdbc.annotation.JdbcRepository;
import io.micronaut.data.model.query.builder.sql.Dialect;
import io.micronaut.data.repository.CrudRepository;
import pl.baran.domain.entity.DeviceEntity;

import java.util.Optional;

@JdbcRepository(dialect = Dialect.POSTGRES)
public interface DeviceRepository extends CrudRepository<DeviceEntity, Long> {

    Optional<DeviceEntity> findByDeviceKey(String deviceKey);
}
