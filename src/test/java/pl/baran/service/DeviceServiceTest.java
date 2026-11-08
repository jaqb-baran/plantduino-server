package pl.baran.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.baran.domain.SensorEntity;
import pl.baran.domain.SensorRegistration;
import pl.baran.repository.DeviceRepository;
import pl.baran.repository.SensorRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeviceServiceTest {

    @Mock
    DeviceRepository deviceRepository;

    @Mock
    SensorRepository sensorRepository;

    DeviceService deviceService;

    @BeforeEach
    void setUp() {
        deviceService = new DeviceService(deviceRepository, sensorRepository);
    }

    @Test
    void registerDevice_savesDeviceIdInRepository() {
        String deviceId = "device-id";

        deviceService.registerDevice(deviceId);

        verify(deviceRepository).registerIfAbsent(deviceId);
        verify(sensorRepository, never()).save(any(SensorEntity.class));
    }

    @Test
    void registerDevice_withNewSensors_savesEachSensorWithItsType() {
        String deviceId = "device-id";
        List<SensorRegistration> sensors = List.of(
                new SensorRegistration("sensor-1", "soil_moisture"),
                new SensorRegistration("sensor-2", "temperature")
        );
        when(sensorRepository.existsByDeviceIdAndSensorId(eq(deviceId), any())).thenReturn(false);

        deviceService.registerDevice(deviceId, sensors);

        ArgumentCaptor<SensorEntity> captor = ArgumentCaptor.forClass(SensorEntity.class);
        verify(deviceRepository).registerIfAbsent(deviceId);
        verify(sensorRepository, times(2)).save(captor.capture());
        List<SensorEntity> saved = captor.getAllValues();
        assertEquals("sensor-1", saved.get(0).getSensorId());
        assertEquals("soil_moisture", saved.get(0).getSensorType());
        assertEquals("sensor-2", saved.get(1).getSensorId());
        assertEquals("temperature", saved.get(1).getSensorType());
        assertTrue(saved.stream().allMatch(s -> deviceId.equals(s.getDeviceId())));
    }

    @Test
    void registerDevice_WhenSensorAlreadyExists_doesNotSaveButUpdatesIt() {
        String deviceId = "device-id";
        SensorEntity existing = new SensorEntity(deviceId, "sensor-1", "old_type");
        existing.setId(5L);
        when(sensorRepository.findByDeviceIdAndSensorId(deviceId, "sensor-1")).thenReturn(Optional.of(existing));

        deviceService.registerDevice(deviceId, List.of(new SensorRegistration("sensor-1", "new_type")));

        ArgumentCaptor<SensorEntity> captor = ArgumentCaptor.forClass(SensorEntity.class);
        verify(sensorRepository, times(1)).save(captor.capture());
        assertSame(existing, captor.getValue());
        assertEquals(5L, captor.getValue().getId());
        assertEquals("new_type", captor.getValue().getSensorType());
    }
}