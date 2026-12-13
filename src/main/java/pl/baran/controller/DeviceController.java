package pl.baran.controller;

import io.micronaut.http.MediaType;
import io.micronaut.http.annotation.*;
import io.micronaut.validation.Validated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import pl.baran.service.SensorRegistrationPayloadParser;
import pl.baran.validation.Identifiers;
import pl.baran.controller.dto.res.DeviceResponse;
import pl.baran.domain.dto.SensorRegistrationDto;
import pl.baran.domain.shared.SensorType;
import pl.baran.controller.dto.req.DeviceRegistrationRequest;
import pl.baran.service.DeviceService;

import java.util.List;

@Validated
@Controller("/api/device")
public class DeviceController {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    @Get
    public List<DeviceResponse> listDevices() {
        return deviceService.listDevices();
    }

    @Post
    public void register(@Body @Valid DeviceRegistrationRequest request) {
        deviceService.registerDevice(request.deviceId(), request.sensors()
                .stream()
                .map(sensor -> new SensorRegistrationDto(sensor.sensorId(), SensorType.fromString(sensor.sensorType())))
                .toList());
    }

    @Post(value = "/{deviceKey}/register")
    @Consumes(MediaType.TEXT_PLAIN)
    @Produces(MediaType.TEXT_PLAIN)
    public String registerFromText(@PathVariable @NotBlank @Size(max = Identifiers.MAX_LENGTH) @Pattern(regexp = Identifiers.ID_PATTERN) String deviceKey,
                                   @Body String payload) {
        deviceService.registerDevice(deviceKey, SensorRegistrationPayloadParser.parse(payload));
        return "OK";
    }

    @Post(value = "/{deviceKey}/telemetry")
    @Produces(MediaType.TEXT_PLAIN)
    public String submitTelemetry(@PathVariable @NotBlank String deviceKey, @Body @Valid String payload) {
        deviceService.submitTelemetry(deviceKey, payload);
        return "OK";
    }
}
