package pl.baran.service;

import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import pl.baran.controller.dto.res.DeviceResponse;
import pl.baran.controller.dto.res.SensorResponse;
import pl.baran.domain.entity.DeviceEntity;
import pl.baran.domain.entity.SensorEntity;
import pl.baran.domain.shared.SensorType;
import pl.baran.repository.DeviceRepository;
import pl.baran.repository.SensorRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@MicronautTest(environments = "test", transactional = false)
class DeviceServiceListDevicesH2Test {

    @Inject
    DeviceService deviceService;

    @Inject
    DeviceRepository deviceRepository;

    @Inject
    SensorRepository sensorRepository;

    @Test
    void listDevices_deviceWithoutSensors_returnsEmptySensorList() {
        //given
        DeviceEntity device = deviceRepository.save(new DeviceEntity("list-dev-empty"));

        //when
        DeviceResponse response = findResponse(deviceService.listDevices(), device);

        //then
        assertEquals("list-dev-empty", response.deviceKey());
        assertTrue(response.sensors().isEmpty());
    }

    @Test
    void listDevices_deviceWithSensors_returnsSensorDetails() {
        //given
        DeviceEntity device = deviceRepository.save(new DeviceEntity("list-dev-sensors"));
        SensorEntity moisture = sensorRepository.save(new SensorEntity(device, "moisture-1", SensorType.SOIL_MOISTURE));
        SensorEntity second = sensorRepository.save(new SensorEntity(device, "moisture-2", SensorType.SOIL_MOISTURE));

        //when
        DeviceResponse response = findResponse(deviceService.listDevices(), device);

        //then
        assertEquals(2, response.sensors().size());
        assertTrue(response.sensors().contains(
                new SensorResponse(moisture.id(), "moisture-1", SensorType.SOIL_MOISTURE)));
        assertTrue(response.sensors().contains(
                new SensorResponse(second.id(), "moisture-2", SensorType.SOIL_MOISTURE)));
    }

    @Test
    void listDevices_sensorsAreAssignedToCorrectDevices() {
        //given
        DeviceEntity deviceA = deviceRepository.save(new DeviceEntity("list-dev-a"));
        DeviceEntity deviceB = deviceRepository.save(new DeviceEntity("list-dev-b"));
        DeviceEntity deviceC = deviceRepository.save(new DeviceEntity("list-dev-c"));
        SensorEntity sensorA = sensorRepository.save(new SensorEntity(deviceA, "sensor-a", SensorType.SOIL_MOISTURE));
        SensorEntity sensorB = sensorRepository.save(new SensorEntity(deviceB, "sensor-b", SensorType.SOIL_MOISTURE));

        //when
        List<DeviceResponse> responses = deviceService.listDevices();

        //then
        assertEquals(List.of(sensorA.id()), sensorIds(findResponse(responses, deviceA)));
        assertEquals(List.of(sensorB.id()), sensorIds(findResponse(responses, deviceB)));
        assertTrue(findResponse(responses, deviceC).sensors().isEmpty());
    }

    @Test
    void listDevices_includesRegisteredDeviceWithSensors() {
        //given
        deviceService.registerDevice("list-dev-registered",
                List.of(new pl.baran.domain.dto.SensorRegistrationDto("reg-sensor", SensorType.SOIL_MOISTURE)));

        //when
        DeviceResponse response = deviceService.listDevices().stream()
                .filter(device -> device.deviceKey().equals("list-dev-registered"))
                .findFirst()
                .orElseThrow();

        //then
        assertEquals(1, response.sensors().size());
        assertEquals("reg-sensor", response.sensors().getFirst().sensorKey());
    }

    private DeviceResponse findResponse(List<DeviceResponse> responses, DeviceEntity device) {
        return responses.stream()
                .filter(response -> response.id().equals(device.id()))
                .findFirst()
                .orElseThrow();
    }

    private List<Long> sensorIds(DeviceResponse response) {
        return response.sensors().stream().map(SensorResponse::id).toList();
    }
}
