package pl.baran.service;

import jakarta.inject.Singleton;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import pl.baran.controller.dto.res.DeviceResponse;
import pl.baran.controller.dto.res.SensorResponse;
import pl.baran.domain.dto.SensorReadingDto;
import pl.baran.domain.dto.SensorRegistrationDto;
import pl.baran.domain.entity.DeviceEntity;
import pl.baran.domain.entity.SensorEntity;
import pl.baran.domain.entity.TelemetryReadingEntity;
import pl.baran.exception.NotFoundException;
import pl.baran.repository.DeviceRepository;
import pl.baran.repository.SensorRepository;
import pl.baran.repository.TelemetryReadingRepository;

import java.time.Instant;
import java.util.List;

@Singleton
public class DeviceService {

    private final DeviceRepository deviceRepository;
    private final SensorRepository sensorRepository;
    private final TelemetryReadingRepository telemetryReadingRepository;

    public DeviceService(DeviceRepository deviceRepository, SensorRepository sensorRepository, TelemetryReadingRepository telemetryReadingRepository) {
        this.deviceRepository = deviceRepository;
        this.sensorRepository = sensorRepository;
        this.telemetryReadingRepository = telemetryReadingRepository;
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

    public void submitTelemetry(@NotBlank String deviceKey, @Valid String rawPayload) {
        DeviceEntity device = deviceRepository.findByDeviceKey(deviceKey)
                .orElseThrow(() -> new NotFoundException("Device with key " + deviceKey + " does not exist"));

        List<SensorReadingDto> readings = TelemetryPayloadParser.parse(rawPayload);

        for (SensorReadingDto reading : readings) {
            persistTelemetryReading(reading, device);
        }
    }

    @Transactional
    void persistTelemetryReading(SensorReadingDto reading, DeviceEntity device) {
        SensorEntity sensor = sensorRepository.findByDeviceAndSensorKey(device, reading.sensorKey())
                .orElseGet(() -> sensorRepository.save(new SensorEntity(device, reading.sensorKey(), reading.sensorType())));

        TelemetryReadingEntity readingEntity = new TelemetryReadingEntity(sensor, reading.value(), Instant.now());

        telemetryReadingRepository.save(readingEntity);
    }

    public List<SensorResponse> listSensors(@NotBlank Long deviceId) {
        return deviceRepository.findById(deviceId)
                .map(sensorRepository::findByDevice)
                .map(sensors -> sensors.stream()
                        .map(sensor -> new SensorResponse(sensor.id(), sensor.sensorKey(), sensor.sensorType()))
                        .toList())
                .orElseThrow();
    }

    public List<DeviceResponse> listDevices() {
        return deviceRepository.findAll()
                .stream()
                .map(device -> new DeviceResponse(device.id(), device.deviceKey()))
                .toList();
    }
}
