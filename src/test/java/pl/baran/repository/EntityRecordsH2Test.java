package pl.baran.repository;

import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import pl.baran.domain.entity.DeviceEntity;
import pl.baran.domain.entity.SensorEntity;
import pl.baran.domain.shared.SensorType;

import static org.junit.jupiter.api.Assertions.*;

@MicronautTest(environments = "test", transactional = false)
class EntityRecordsH2Test {

    @Inject
    DeviceRepository deviceRepository;

    @Inject
    SensorRepository sensorRepository;

    @Test
    void saveDevice_populatesGeneratedIdAndCreationDate() {
        DeviceEntity saved = deviceRepository.save(new DeviceEntity("device-1"));

        assertNotNull(saved.id());
        assertNotNull(saved.registeredAt());
        assertEquals("device-1", saved.deviceKey());
        assertEquals(saved.id(), deviceRepository.findByDeviceKey("device-1").orElseThrow().id());
    }

    @Test
    void saveSensor_persistsRelationAndUpdatePreservesIdentity() {
        DeviceEntity device = deviceRepository.save(new DeviceEntity("device-2"));
        SensorEntity saved = sensorRepository.save(new SensorEntity(device, "sensor-1", SensorType.TEMPERATURE));

        assertNotNull(saved.id());
        assertNotNull(saved.firstSeenAt());

        SensorEntity updated = sensorRepository.update(saved.withSensorType(SensorType.HUMIDITY));
        SensorEntity found = sensorRepository.findByDeviceAndSensorKey(device, "sensor-1").orElseThrow();

        assertEquals(saved.id(), updated.id());
        assertEquals(SensorType.HUMIDITY, found.sensorType());
        assertEquals(device.id(), found.device().id());
    }
}
