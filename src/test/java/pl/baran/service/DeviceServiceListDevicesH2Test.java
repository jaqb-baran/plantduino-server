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
import pl.baran.repository.TelemetryReadingRepository;
import pl.baran.domain.entity.TelemetryReadingEntity;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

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

    @Inject
    TelemetryReadingRepository telemetryReadingRepository;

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
                new SensorResponse(moisture.getId(), "moisture-1", SensorType.SOIL_MOISTURE, null)));
        assertTrue(response.sensors().contains(
                new SensorResponse(second.getId(), "moisture-2", SensorType.SOIL_MOISTURE, null)));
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
        assertEquals(List.of(sensorA.getId()), sensorIds(findResponse(responses, deviceA)));
        assertEquals(List.of(sensorB.getId()), sensorIds(findResponse(responses, deviceB)));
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

    @Test
    void listDevices_returnsOnlyLatestReadingPerSensor() {
        //given
        DeviceEntity device = deviceRepository.save(new DeviceEntity("list-dev-readings"));
        SensorEntity sensor = sensorRepository.save(new SensorEntity(device, "r-sensor", SensorType.SOIL_MOISTURE));
        SensorEntity noReadings = sensorRepository.save(new SensorEntity(device, "r-sensor-empty", SensorType.SOIL_MOISTURE));
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        telemetryReadingRepository.save(new TelemetryReadingEntity(sensor, 10.0, now.minusSeconds(120)));
        telemetryReadingRepository.save(new TelemetryReadingEntity(sensor, 30.0, now));
        telemetryReadingRepository.save(new TelemetryReadingEntity(sensor, 20.0, now.minusSeconds(60)));

        //when
        DeviceResponse response = findResponse(deviceService.listDevices(), device);

        //then
        SensorResponse withReading = response.sensors().stream().filter(s -> s.id().equals(sensor.getId())).findFirst().orElseThrow();
        SensorResponse without = response.sensors().stream().filter(s -> s.id().equals(noReadings.getId())).findFirst().orElseThrow();
        assertEquals(30.0, withReading.latestReading().value());
        assertEquals(now, withReading.latestReading().recordedAt());
        assertNull(without.latestReading());
    }

    private DeviceResponse findResponse(List<DeviceResponse> responses, DeviceEntity device) {
        return responses.stream()
                .filter(response -> response.id().equals(device.getId()))
                .findFirst()
                .orElseThrow();
    }

    private List<Long> sensorIds(DeviceResponse response) {
        return response.sensors().stream().map(SensorResponse::id).toList();
    }
}
