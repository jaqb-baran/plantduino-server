package pl.baran.controller;

import io.micronaut.http.MediaType;
import io.micronaut.http.annotation.*;
import io.micronaut.validation.Validated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import pl.baran.controller.dto.res.DeviceResponse;
import pl.baran.controller.dto.res.SensorResponse;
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

    @Get("/{deviceId}/sensors")
    public List<SensorResponse> listSensors(@NotBlank Long deviceId) {
        return deviceService.listSensors(deviceId);
    }

    @Post
    public void register(@Body @Valid DeviceRegistrationRequest request) {
        deviceService.registerDevice(request.deviceId(), request.sensors()
                .stream()
                .map(sensor -> new SensorRegistrationDto(sensor.sensorId(), SensorType.fromString(sensor.sensorType())))
                .toList());
    }

    @Post(value = "/{deviceKey}/telemetry")
    @Produces(MediaType.TEXT_PLAIN)
    public String submitTelemetry(@PathVariable @NotBlank String deviceKey, @Body @Valid String payload) {
        deviceService.submitTelemetry(deviceKey, payload);
        return "OK";
    }
}
