package pl.baran.service;

import jakarta.inject.Singleton;
import jakarta.transaction.Transactional;
import org.jspecify.annotations.NonNull;
import pl.baran.controller.dto.req.PlantCreateRequest;
import pl.baran.controller.dto.res.LatestReadingResponse;
import pl.baran.controller.dto.res.PlantResponse;
import pl.baran.controller.dto.res.SensorResponse;
import pl.baran.domain.entity.PlantEntity;
import pl.baran.domain.entity.PlantSensorAssignmentEntity;
import pl.baran.domain.entity.SensorEntity;
import pl.baran.repository.*;

import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Singleton
public class PlantService {

    private final DeviceRepository deviceRepository;
    private final SensorRepository sensorRepository;
    private final TelemetryService telemetryService;
    private final PlantRepository plantRepository;
    private final PlantSensorAssigmentRepository plantSensorAssigmentRepository;

    PlantService(DeviceRepository deviceRepository,
                 SensorRepository sensorRepository,
                 TelemetryService telemetryService,
                 PlantRepository plantRepository,
                 PlantSensorAssigmentRepository plantSensorAssigmentRepository) {
        this.deviceRepository = deviceRepository;
        this.sensorRepository = sensorRepository;
        this.telemetryService = telemetryService;
        this.plantRepository = plantRepository;
        this.plantSensorAssigmentRepository = plantSensorAssigmentRepository;
    }


    public List<PlantResponse> listPlants() {
        List<PlantEntity> plants = plantRepository.findAll();
        Map<Long, List<SensorEntity>> sensorsByPlant = new HashMap<>();
        Set<Long> sensorIds = new HashSet<>();

        for (PlantEntity plant : plants) {
            List<SensorEntity> sensors = fetchSensors(plant);
            sensorsByPlant.put(plant.getId(), sensors);
            sensors.forEach(sensor -> sensorIds.add(sensor.getId()));
        }

        Map<Long, LatestReadingResponse> latestReadings = telemetryService.findLatestReadings(sensorIds);

        return plants.stream()
                .map(plant -> mapToPlantResponse(plant, sensorsByPlant.get(plant.getId()), latestReadings))
                .toList();
    }

    private static @NonNull PlantResponse mapToPlantResponse(PlantEntity plant,
                                                             List<SensorEntity> sensorsByPlant,
                                                             Map<Long, LatestReadingResponse> latestReadings) {
        return new PlantResponse(plant.getId(), plant.getName(),
                sensorsByPlant
                        .stream()
                        .map(sensor -> mapToSensorResponse(sensor, latestReadings.get(sensor.getId())))
                        .toList());
    }

    private static @NonNull SensorResponse mapToSensorResponse(SensorEntity sensor, LatestReadingResponse latestReadings) {
        return new SensorResponse(sensor.getId(), sensor.getSensorKey(), sensor.getSensorType(), latestReadings);
    }

    private List<SensorEntity> fetchSensors(PlantEntity plant) {
        return plantSensorAssigmentRepository.findByPlantId(plant.getId())
                .stream()
                .map(PlantSensorAssignmentEntity::getSensor)
                .toList();
    }

    public PlantResponse createPlant(PlantCreateRequest plantRequest) {
        PlantEntity plant = plantRepository.save(new PlantEntity(plantRequest.plantName()));
        return new PlantResponse(plant.getId(), plant.getName(), List.of());
    }

    @Transactional
    public void deletePlant(Long plantId) {
        plantSensorAssigmentRepository.deleteByPlantId(plantId);
        plantRepository.deleteById(plantId);
    }

    @Transactional
    public void mapSensor(Long plantId, Long sensorId) {
        PlantEntity plant = plantRepository.findById(plantId).orElseThrow();
        SensorEntity sensor = sensorRepository.findById(sensorId).orElseThrow();

        plantSensorAssigmentRepository.updateValidToByPlantIdAndSensorIdAndValidToIsNull(plant.getId(), sensor.getId(), Instant.now());
        plantSensorAssigmentRepository.save(new PlantSensorAssignmentEntity(plant, sensor, Instant.now(), null));
    }

    public void unmapSensor(Long plantId, Long sensorId) {
        PlantEntity plant = plantRepository.findById(plantId).orElseThrow();
        SensorEntity sensor = sensorRepository.findById(sensorId).orElseThrow();

        plantSensorAssigmentRepository.updateValidToByPlantIdAndSensorIdAndValidToIsNull(plant.getId(), sensor.getId(), Instant.now());
    }
}
