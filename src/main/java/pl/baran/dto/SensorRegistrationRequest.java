package pl.baran.dto;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import pl.baran.validation.Identifiers;

@Serdeable
public class SensorRegistrationRequest {

    @NotBlank
    @Size(max = Identifiers.MAX_LENGTH)
    @Pattern(regexp = Identifiers.ID_PATTERN, message = "sensor_id may only contain letters, digits, underscores, hyphens, and periods")
    private String sensorId;

    @NotBlank
    @Size(max = Identifiers.MAX_LENGTH)
    private String sensorType;

    public SensorRegistrationRequest() {

    }

    public SensorRegistrationRequest(String sensorId, String sensorType) {
        this.sensorId = sensorId;
        this.sensorType = sensorType;
    }

    public String getSensorId() {
        return sensorId;
    }

    public void setSensorId(String sensorId) {
        this.sensorId = sensorId;
    }

    public String getSensorType() {
        return sensorType;
    }

    public void setSensorType(String sensorType) {
        this.sensorType = sensorType;
    }
}
