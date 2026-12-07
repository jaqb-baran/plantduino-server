package pl.baran.service;

import jakarta.inject.Singleton;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.jspecify.annotations.NonNull;
import pl.baran.controller.dto.res.DeviceResponse;
import pl.baran.controller.dto.res.LatestReadingResponse;
import pl.baran.controller.dto.res.SensorResponse;
import pl.baran.domain.dto.ToBeSavedTelemetryReadingDto;
import pl.baran.domain.dto.SensorRegistrationDto;
import pl.baran.domain.entity.DeviceEntity;
import pl.baran.domain.entity.SensorEntity;
import pl.baran.domain.entity.TelemetryReadingEntity;
import pl.baran.exception.NotFoundException;
import pl.baran.repository.DeviceRepository;
import pl.baran.repository.SensorRepository;
import pl.baran.repository.TelemetryReadingRepository;

import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Singleton
public class DeviceService {

    private final DeviceRepository deviceRepository;
    private final SensorRepository sensorRepository;
    private final TelemetryReadingRepository telemetryReadingRepository;
    private final TelemetryService telemetryService;

    public DeviceService(DeviceRepository deviceRepository, SensorRepository sensorRepository, TelemetryReadingRepository telemetryReadingRepository, TelemetryService telemetryService) {
        this.deviceRepository = deviceRepository;
        this.sensorRepository = sensorRepository;
        this.telemetryReadingRepository = telemetryReadingRepository;
        this.telemetryService = telemetryService;
    }

    @Transactional
    public void registerDevice(String deviceId, List<SensorRegistrationDto> sensors) {
        DeviceEntity deviceEntity = deviceRepository.findByDeviceKey(deviceId)
                .orElseGet(() -> deviceRepository.save(new DeviceEntity(deviceId)));

        for(SensorRegistrationDto sensorDto : sensors) {
            SensorEntity sensorEntity = sensorRepository.findByDeviceAndSensorKey(deviceEntity, sensorDto.sensorId())
                    .orElseGet(() -> new SensorEntity(deviceEntity, sensorDto.sensorId(), sensorDto.sensorType()));

            sensorEntity.setSensorType(sensorDto.sensorType());
            sensorRepository.save(sensorEntity);
        }
    }

    public void registerDevice(String deviceId) {
        this.registerDevice(deviceId, List.of());
    }

    public void submitTelemetry(@NotBlank String deviceKey, @Valid String rawPayload) {
        DeviceEntity device = deviceRepository.findByDeviceKey(deviceKey)
                .orElseThrow(() -> new NotFoundException("Device with key " + deviceKey + " does not exist"));

        List<ToBeSavedTelemetryReadingDto> readings = TelemetryPayloadParser.parse(rawPayload);

        for (ToBeSavedTelemetryReadingDto reading : readings) {
            persistTelemetryReading(reading, device);
        }
    }

    @Transactional
    void persistTelemetryReading(ToBeSavedTelemetryReadingDto reading, DeviceEntity device) {
        SensorEntity sensor = sensorRepository.findByDeviceAndSensorKey(device, reading.sensorKey())
                .orElseGet(() -> sensorRepository.save(new SensorEntity(device, reading.sensorKey(), reading.sensorType())));

        TelemetryReadingEntity readingEntity = new TelemetryReadingEntity(sensor, reading.value(), Instant.now());

        telemetryReadingRepository.save(readingEntity);
    }

    public List<DeviceResponse> listDevices() {
        List<DeviceEntity> devices = deviceRepository.findAll();
        Map<Long, List<SensorEntity>> sensorsByDevice = new HashMap<>();
        Set<Long> sensorIds = new HashSet<>();

        for (DeviceEntity device : devices) {
            List<SensorEntity> sensors = sensorRepository.findByDevice(device);
            sensorsByDevice.put(device.getId(), sensors);
            sensors.forEach(sensor -> sensorIds.add(sensor.getId()));
        }

        Map<Long, LatestReadingResponse> latestReadings = telemetryService.findLatestReadings(sensorIds);

        return devices.stream()
                .map(device -> mapToDeviceResponse(device, sensorsByDevice.get(device.getId()), latestReadings))
                .toList();
    }

    private static @NonNull DeviceResponse mapToDeviceResponse(DeviceEntity device, List<SensorEntity> sensorsByDevice, Map<Long, LatestReadingResponse> latestReadings) {
        return new DeviceResponse(device.getId(),
                device.getDeviceKey(),
                sensorsByDevice.stream()
                        .map(sensor -> mapToSensorResponse(sensor, latestReadings.get(sensor.getId())))
                        .toList());
    }

    private static @NonNull SensorResponse mapToSensorResponse(SensorEntity sensor, LatestReadingResponse latestReading) {
        return new SensorResponse(sensor.getId(), sensor.getSensorKey(), sensor.getSensorType(), latestReading);
    }
}
