package pl.baran.controller;

import io.micronaut.http.MediaType;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.Produces;
import io.micronaut.validation.Validated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import pl.baran.domain.SensorRegistrationDto;
import pl.baran.domain.SensorType;
import pl.baran.dto.DeviceRegistrationRequest;
import pl.baran.service.DeviceService;

@Validated
@Controller("/api/device")
public class DeviceController {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    @Post
    public void register(@Body @Valid DeviceRegistrationRequest request) {
        deviceService.registerDevice(request.getDeviceId(), request.getSensors()
                .stream()
                .map(sensor -> new SensorRegistrationDto(sensor.getSensorId(), SensorType.fromString(sensor.getSensorType())))
                .toList());
    }

    @Post(value = "/{deviceKey}/telemetry")
    @Produces(MediaType.TEXT_PLAIN)
    public String submitTelemetry(@NotBlank String deviceKey, @Body @Valid String payload) {
        deviceService.submitTelemetry(deviceKey, payload);
        return "OK";
    }
}
