package pl.baran.repository;

import io.micronaut.data.jdbc.annotation.JdbcRepository;
import io.micronaut.data.model.query.builder.sql.Dialect;
import io.micronaut.data.repository.CrudRepository;
import pl.baran.domain.entity.TelemetryReadingEntity;

@JdbcRepository(dialect = Dialect.POSTGRES)
public interface TelemetryReadingRepository extends CrudRepository<TelemetryReadingEntity, Long> {
}
