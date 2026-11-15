package pl.baran.domain.entity;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.annotation.*;

import java.time.Instant;

@MappedEntity("plants")
public record PlantEntity(
        @Nullable @Id @GeneratedValue(GeneratedValue.Type.AUTO)
        Long id,

        @MappedProperty("name")
        String name,

        @Nullable @DateCreated @MappedProperty("created_at")
        Instant createdAt
) {

    public PlantEntity(String name) {
        this(null, name, null);
    }
}
