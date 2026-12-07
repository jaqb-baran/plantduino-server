package pl.baran.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.baran.domain.entity.DeviceEntity;
import pl.baran.domain.entity.SensorEntity;
import pl.baran.domain.dto.SensorRegistrationDto;
import pl.baran.domain.shared.SensorType;
import pl.baran.repository.DeviceRepository;
import pl.baran.repository.SensorRepository;
import pl.baran.repository.TelemetryReadingRepository;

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

    @Mock
    TelemetryReadingRepository telemetryReadingRepository;

    @Mock
    TelemetryService telemetryService;

    DeviceService deviceService;

    @BeforeEach
    void setUp() {
        deviceService = new DeviceService(deviceRepository, sensorRepository, telemetryReadingRepository, telemetryService);
    }

    private DeviceEntity stubDevice(String key) {
        DeviceEntity device = new DeviceEntity(key);
        device.setId(1L);
        when(deviceRepository.findByDeviceKey(key)).thenReturn(Optional.of(device));
        return device;
    }

    @Test
    void registerDevice_whenAbsent_savesNewDevice_noSensors() {
        //given
        String deviceId = "device-id";
        when(deviceRepository.findByDeviceKey(deviceId)).thenReturn(Optional.empty());
        when(deviceRepository.save(any(DeviceEntity.class))).thenAnswer(arguments -> arguments.getArgument(0));

        //when
        deviceService.registerDevice(deviceId);

        //then
        ArgumentCaptor<DeviceEntity> captor = ArgumentCaptor.forClass(DeviceEntity.class);
        verify(deviceRepository).save(captor.capture());
        assertEquals(deviceId, captor.getValue().getDeviceKey());
        verify(sensorRepository, never()).save(any(SensorEntity.class));
    }

    @Test
    void registerDevice_whenPresent_doesNotSaveDevice() {
        stubDevice("device-id");

        deviceService.registerDevice("device-id");

        verify(deviceRepository, never()).save(any(DeviceEntity.class));
    }

    @Test
    void registerDevice_withNewSensors_savesEachSensorWithItsType() {
        //given
        String deviceId = "device-id";
        DeviceEntity device = stubDevice(deviceId);
        List<SensorRegistrationDto> sensors = List.of(
                new SensorRegistrationDto("sensor-1", SensorType.fromString("soil_moisture")),
                new SensorRegistrationDto("sensor-2", SensorType.fromString("temperature"))
        );
        when(sensorRepository.findByDeviceAndSensorKey(eq(device), any())).thenReturn(Optional.empty());

        //when
        deviceService.registerDevice(deviceId, sensors);

        //then
        ArgumentCaptor<SensorEntity> captor = ArgumentCaptor.forClass(SensorEntity.class);
        verify(sensorRepository, times(2)).save(captor.capture());
        List<SensorEntity> saved = captor.getAllValues();
        assertEquals("sensor-1", saved.get(0).getSensorKey());
        assertEquals(SensorType.fromString("soil_moisture"), saved.get(0).getSensorType());
        assertEquals("sensor-2", saved.get(1).getSensorKey());
        assertEquals(SensorType.fromString("temperature"), saved.get(1).getSensorType());
        assertTrue(saved.stream().allMatch(s -> s.getDevice() == device));
    }

    @Test
    void registerDevice_WhenSensorAlreadyExists_doesNotSaveButUpdatesIt() {
        //given
        String deviceId = "device-id";
        DeviceEntity device = stubDevice(deviceId);
        SensorEntity existingSensor = new SensorEntity(device, "sensor-1", SensorType.fromString("TEMPERATURE"));
        existingSensor.setId(5L);

        when(sensorRepository.findByDeviceAndSensorKey(device, "sensor-1"))
                .thenReturn(Optional.of(existingSensor));

        //when
        deviceService.registerDevice(deviceId, List.of(new SensorRegistrationDto("sensor-1", SensorType.fromString("SOIL_MOISTURE"))));

        //then
        ArgumentCaptor<SensorEntity> captor = ArgumentCaptor.forClass(SensorEntity.class);
        verify(sensorRepository).save(captor.capture());
        assertEquals(5L, captor.getValue().getId());
        assertEquals(SensorType.fromString("SOIL_MOISTURE"), captor.getValue().getSensorType());
    }
}
