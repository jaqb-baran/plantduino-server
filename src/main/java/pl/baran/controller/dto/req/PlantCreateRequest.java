package pl.baran.controller.dto.req;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Serdeable
public record PlantCreateRequest(
        @NotBlank
        @Size(max = 255)
        String plantName
) {
}
