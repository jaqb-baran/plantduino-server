package pl.baran.service;

import jakarta.inject.Singleton;
import jakarta.transaction.Transactional;
import pl.baran.controller.dto.req.PlantCreateRequest;
import pl.baran.controller.dto.res.PlantResponse;
import pl.baran.controller.dto.res.SensorResponse;
import pl.baran.domain.entity.PlantEntity;
import pl.baran.domain.entity.PlantSensorAssignmentEntity;
import pl.baran.domain.entity.SensorEntity;
import pl.baran.repository.*;

import java.time.Instant;
import java.util.List;

@Singleton
public class PlantService {

    private final DeviceRepository deviceRepository;
    private final SensorRepository sensorRepository;
    private final TelemetryReadingRepository telemetryReadingRepository;
    private final PlantRepository plantRepository;
    private final PlantSensorAssigmentRepository plantSensorAssigmentRepository;

    PlantService(DeviceRepository deviceRepository,
                 SensorRepository sensorRepository,
                 TelemetryReadingRepository telemetryReadingRepository,
                 PlantRepository plantRepository,
                 PlantSensorAssigmentRepository plantSensorAssigmentRepository) {
        this.deviceRepository = deviceRepository;
        this.sensorRepository = sensorRepository;
        this.telemetryReadingRepository = telemetryReadingRepository;
        this.plantRepository = plantRepository;
        this.plantSensorAssigmentRepository = plantSensorAssigmentRepository;
    }


    public List<PlantResponse> listPlants() {
        return plantRepository.findAll().stream()
                .map(plant -> {
                    var sensors = fetchSensors(plant);
                    return new PlantResponse(plant.id(), plant.name(), sensors);
                })
                .toList();
    }

    private List<SensorResponse> fetchSensors(PlantEntity plant) {
        return plantSensorAssigmentRepository.findByPlantId(plant.id())
                .stream()
                .map(assigment -> new SensorResponse(assigment.sensor().id(), assigment.sensor().sensorKey(), assigment.sensor().sensorType()))
                .toList();
    }

    public void createPlant(PlantCreateRequest plantRequest) {
        plantRepository.save(new PlantEntity(plantRequest.plantName()));
    }

    public void deletePlant(Long plantId) {
        plantRepository.deleteById(plantId);
    }

    @Transactional
    public void mapSensor(Long plantId, Long sensorId) {
        PlantEntity plant = plantRepository.findById(plantId).orElseThrow();
        SensorEntity sensor = sensorRepository.findById(sensorId).orElseThrow();

        plantSensorAssigmentRepository.updateValidToByPlantIdAndSensorIdAndValidToIsNull(plant.id(), sensor.id(), Instant.now());
        plantSensorAssigmentRepository.save(new PlantSensorAssignmentEntity(plant, sensor, Instant.now(), null));
    }

    public void unmapSensor(Long plantId, Long sensorId) {
        PlantEntity plant = plantRepository.findById(plantId).orElseThrow();
        SensorEntity sensor = sensorRepository.findById(sensorId).orElseThrow();

        plantSensorAssigmentRepository.updateValidToByPlantIdAndSensorIdAndValidToIsNull(plant.id(), sensor.id(), Instant.now());
    }
}
