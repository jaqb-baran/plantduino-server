package pl.baran.service;

import jakarta.inject.Singleton;
import pl.baran.controller.dto.PlantCreateRequest;
import pl.baran.controller.dto.PlantResponse;
import pl.baran.domain.entity.PlantEntity;
import pl.baran.repository.DeviceRepository;
import pl.baran.repository.PlantRepository;
import pl.baran.repository.SensorRepository;
import pl.baran.repository.TelemetryReadingRepository;

import java.util.List;

@Singleton
public class PlantService {

    private final DeviceRepository deviceRepository;
    private final SensorRepository sensorRepository;
    private final TelemetryReadingRepository telemetryReadingRepository;
    private final PlantRepository plantRepository;

    PlantService(DeviceRepository deviceRepository, SensorRepository sensorRepository, TelemetryReadingRepository telemetryReadingRepository, PlantRepository plantRepository) {
        this.deviceRepository = deviceRepository;
        this.sensorRepository = sensorRepository;
        this.telemetryReadingRepository = telemetryReadingRepository;
        this.plantRepository = plantRepository;
    }


    public List<PlantResponse> listPlants() {
        return plantRepository.findAll().stream()
                .map(plant -> new PlantResponse(plant.id(), plant.name()))
                .toList();
    }

    public void createPlant(PlantCreateRequest plantRequest) {
        plantRepository.save(new PlantEntity(plantRequest.plantName()));
    }

        public void deletePlant(Long plantId) {
        plantRepository.deleteById(plantId);
    }
}
