package pl.baran.service;

import jakarta.inject.Singleton;
import jakarta.transaction.Transactional;
import pl.baran.domain.SensorEntity;
import pl.baran.domain.SensorRegistration;
import pl.baran.repository.DeviceRepository;
import pl.baran.repository.SensorRepository;

import java.util.List;

@Singleton
public class DeviceService {

    private final DeviceRepository deviceRepository;
    private final SensorRepository sensorRepository;

    public DeviceService(DeviceRepository deviceRepository, SensorRepository sensorRepository) {
        this.deviceRepository = deviceRepository;
        this.sensorRepository = sensorRepository;
    }

    @Transactional
    public void registerDevice(String deviceId, List<SensorRegistration> sensors) {
        deviceRepository.registerIfAbsent(deviceId);
        for(SensorRegistration sensor : sensors) {
            SensorEntity entity = sensorRepository.findByDeviceIdAndSensorId(deviceId, sensor.sensorId())
                    .orElseGet(() -> new SensorEntity(deviceId, sensor.sensorId(), sensor.sensorType()));
            entity.setSensorType(sensor.sensorType());
            sensorRepository.save(entity);
        }
    }

    public void registerDevice(String deviceId) {
        this.registerDevice(deviceId, List.of());
    }
}
