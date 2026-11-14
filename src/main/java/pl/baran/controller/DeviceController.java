package pl.baran.controller;

import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Post;
import io.micronaut.validation.Validated;
import jakarta.validation.Valid;
import pl.baran.domain.SensorRegistrationDto;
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
                .map(sensor -> new SensorRegistrationDto(sensor.getSensorId(), sensor.getSensorType()))
                .toList());
    }
}
