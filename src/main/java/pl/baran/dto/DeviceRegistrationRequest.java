package pl.baran.dto;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import pl.baran.validation.Identifiers;

import java.util.ArrayList;
import java.util.List;

@Serdeable
public class DeviceRegistrationRequest {

    @NotBlank
    @Size(max = Identifiers.MAX_LENGTH)
    @Pattern(regexp = Identifiers.ID_PATTERN, message = "device_id may only contain letters, digits, underscores, hyphens, and periods")
    private String deviceId;

    @Valid
    private List<SensorRegistrationRequest> sensors = new ArrayList<>();

    public DeviceRegistrationRequest() {

    }

    public DeviceRegistrationRequest(String deviceId, List<SensorRegistrationRequest> sensors) {
        this.deviceId = deviceId;
        this.sensors = sensors;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    public List<SensorRegistrationRequest> getSensors() {
        return sensors;
    }

    public void setSensors(List<SensorRegistrationRequest> sensors) {
        this.sensors = sensors;
    }
}
