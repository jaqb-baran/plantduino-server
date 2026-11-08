package pl.baran.repository;

import io.micronaut.data.annotation.Query;
import io.micronaut.data.jdbc.annotation.JdbcRepository;
import io.micronaut.data.model.query.builder.sql.Dialect;
import io.micronaut.data.repository.CrudRepository;
import pl.baran.domain.DeviceEntity;

@JdbcRepository(dialect = Dialect.POSTGRES)
public interface DeviceRepository extends CrudRepository<DeviceEntity, Long> {

    @Query("INSERT INTO devices (device_id) VALUES (:deviceId) ON CONFLICT (device_id) DO NOTHING")
    void registerIfAbsent(String deviceId);
}
