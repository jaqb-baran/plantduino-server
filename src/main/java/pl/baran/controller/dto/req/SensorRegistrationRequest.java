package pl.baran.controller.dto.req;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import pl.baran.validation.Identifiers;

@Serdeable
public record SensorRegistrationRequest(
        @NotBlank
        @Size(max = Identifiers.MAX_LENGTH)
        @Pattern(regexp = Identifiers.ID_PATTERN, message = "sensor_id may only contain letters, digits, underscores, hyphens, and periods")
        String sensorId,

        @NotBlank
        @Size(max = Identifiers.MAX_LENGTH)
        String sensorType
) {
}
