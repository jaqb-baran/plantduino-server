package pl.baran.repository;


import io.micronaut.data.jdbc.annotation.JdbcRepository;
import io.micronaut.data.model.query.builder.sql.Dialect;
import io.micronaut.data.repository.CrudRepository;
import pl.baran.domain.entity.PlantEntity;

@JdbcRepository(dialect = Dialect.POSTGRES)
public interface PlantRepository extends CrudRepository<PlantEntity, Long> {
}
