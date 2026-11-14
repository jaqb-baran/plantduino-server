package pl.baran.service;

import jakarta.inject.Singleton;
import jakarta.transaction.Transactional;
import pl.baran.domain.DeviceEntity;
import pl.baran.domain.SensorEntity;
import pl.baran.domain.SensorRegistrationDto;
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
    public void registerDevice(String deviceId, List<SensorRegistrationDto> sensors) {
        DeviceEntity deviceEntity = deviceRepository.findByDeviceKey(deviceId)
                .orElseGet(() -> deviceRepository.save(new DeviceEntity(deviceId)));

        for(SensorRegistrationDto sensorDto : sensors) {
            SensorEntity sensorEntity = sensorRepository.findByDeviceAndSensorKey(deviceEntity, sensorDto.sensorId())
                    .orElseGet(() -> new SensorEntity(deviceEntity, sensorDto.sensorId(), sensorDto.sensorType()));

            sensorRepository.save(sensorEntity.withSensorType(sensorDto.sensorType()));
        }
    }

    public void registerDevice(String deviceId) {
        this.registerDevice(deviceId, List.of());
    }
}
