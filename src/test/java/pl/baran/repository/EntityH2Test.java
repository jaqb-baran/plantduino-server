package pl.baran.repository;

import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import pl.baran.domain.entity.DeviceEntity;
import pl.baran.domain.entity.SensorEntity;
import pl.baran.domain.entity.TelemetryReadingEntity;
import pl.baran.domain.shared.SensorType;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

@MicronautTest(environments = "test", transactional = false)
class EntityH2Test {

    @Inject
    DeviceRepository deviceRepository;

    @Inject
    SensorRepository sensorRepository;

    @Inject
    TelemetryReadingRepository telemetryReadingRepository;

    @Test
    void saveDevice_populatesGeneratedIdAndCreationDate() {
        DeviceEntity saved = deviceRepository.save(new DeviceEntity("device-1"));

        assertNotNull(saved.getId());
        assertNotNull(saved.getRegisteredAt());
        assertEquals("device-1", saved.getDeviceKey());
        assertEquals(saved.getId(), deviceRepository.findByDeviceKey("device-1").orElseThrow().getId());
    }

    @Test
    void saveSensor_persistsRelationAndUpdatePreservesIdentity() {
        DeviceEntity device = deviceRepository.save(new DeviceEntity("device-2"));
        SensorEntity saved = sensorRepository.save(new SensorEntity(device, "sensor-1", SensorType.TEMPERATURE));

        assertNotNull(saved.getId());
        assertNotNull(saved.getFirstSeenAt());

        saved.setSensorType(SensorType.HUMIDITY);
        SensorEntity updated = sensorRepository.update(saved);
        SensorEntity found = sensorRepository.findByDeviceAndSensorKey(device, "sensor-1").orElseThrow();

        assertEquals(saved.getId(), updated.getId());
        assertEquals(SensorType.HUMIDITY, found.getSensorType());
        assertEquals(device.getId(), found.getDevice().getId());
    }

    @Test
    void telemetryReadingFindAll_withoutJoin_returnsSensorReferenceWithId() {
        DeviceEntity device = deviceRepository.save(new DeviceEntity("device-3"));
        SensorEntity sensor = sensorRepository.save(new SensorEntity(device, "sensor-3", SensorType.TEMPERATURE));
        telemetryReadingRepository.save(new TelemetryReadingEntity(sensor, 21.5, Instant.now()));

        assertTrue(telemetryReadingRepository.findAll().stream()
                .anyMatch(reading -> sensor.getId().equals(reading.getSensor().getId())));
    }
}
