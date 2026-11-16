package pl.baran.controller.dto.req;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import pl.baran.validation.Identifiers;

import java.util.List;

@Serdeable
public record DeviceRegistrationRequest(
        @NotBlank
        @Size(max = Identifiers.MAX_LENGTH)
        @Pattern(regexp = Identifiers.ID_PATTERN, message = "device_id may only contain letters, digits, underscores, hyphens, and periods")
        String deviceId,

        @Valid
        List<SensorRegistrationRequest> sensors
) {
    public DeviceRegistrationRequest {
        if (sensors == null) {
            sensors = List.of();
        }
    }
}
