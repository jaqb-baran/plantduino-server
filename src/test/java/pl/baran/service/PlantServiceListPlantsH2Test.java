package pl.baran.service;

import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import pl.baran.controller.dto.res.PlantResponse;
import pl.baran.controller.dto.res.SensorResponse;
import pl.baran.domain.entity.DeviceEntity;
import pl.baran.domain.entity.PlantEntity;
import pl.baran.domain.entity.SensorEntity;
import pl.baran.domain.shared.SensorType;
import pl.baran.repository.DeviceRepository;
import pl.baran.repository.PlantRepository;
import pl.baran.repository.SensorRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@MicronautTest(environments = "test", transactional = false)
class PlantServiceListPlantsH2Test {

    @Inject
    PlantService plantService;

    @Inject
    DeviceRepository deviceRepository;

    @Inject
    SensorRepository sensorRepository;

    @Inject
    PlantRepository plantRepository;

    @Test
    void listPlants_plantWithoutSensors_returnsEmptySensorList() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("list-plant-empty"));

        //when
        PlantResponse response = findResponse(plant);

        //then
        assertEquals("list-plant-empty", response.name());
        assertTrue(response.sensors().isEmpty());
    }

    @Test
    void listPlants_plantWithMappedSensors_returnsThoseSensors() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("list-plant-sensors"));
        SensorEntity first = createSensor("list-device-1", "list-sensor-1");
        SensorEntity second = createSensor("list-device-2", "list-sensor-2");
        plantService.mapSensor(plant.id(), first.id());
        plantService.mapSensor(plant.id(), second.id());

        //when
        PlantResponse response = findResponse(plant);

        //then
        assertEquals(List.of(first.id(), second.id()), sensorIds(response).stream().sorted().toList());
    }

    @Test
    void listPlants_sensorsAreAssignedToCorrectPlants() {
        //given
        PlantEntity plantA = plantRepository.save(new PlantEntity("list-plant-a"));
        PlantEntity plantB = plantRepository.save(new PlantEntity("list-plant-b"));
        PlantEntity plantC = plantRepository.save(new PlantEntity("list-plant-c"));
        SensorEntity sensorA = createSensor("list-device-a", "list-sensor-a");
        SensorEntity sensorB = createSensor("list-device-b", "list-sensor-b");
        plantService.mapSensor(plantA.id(), sensorA.id());
        plantService.mapSensor(plantB.id(), sensorB.id());

        //when
        List<PlantResponse> responses = plantService.listPlants();

        //then
        assertEquals(List.of(sensorA.id()), sensorIds(findResponse(responses, plantA)));
        assertEquals(List.of(sensorB.id()), sensorIds(findResponse(responses, plantB)));
        assertTrue(findResponse(responses, plantC).sensors().isEmpty());
    }

    @Test
    void listPlants_includesAllSavedPlants() {
        //given
        PlantEntity plantA = plantRepository.save(new PlantEntity("list-all-a"));
        PlantEntity plantB = plantRepository.save(new PlantEntity("list-all-b"));

        //when
        List<Long> ids = plantService.listPlants().stream().map(PlantResponse::id).toList();

        //then
        assertTrue(ids.contains(plantA.id()));
        assertTrue(ids.contains(plantB.id()));
    }

    private SensorEntity createSensor(String deviceKey, String sensorKey) {
        DeviceEntity device = deviceRepository.save(new DeviceEntity(deviceKey));
        return sensorRepository.save(new SensorEntity(device, sensorKey, SensorType.SOIL_MOISTURE));
    }

    private PlantResponse findResponse(PlantEntity plant) {
        return findResponse(plantService.listPlants(), plant);
    }

    private PlantResponse findResponse(List<PlantResponse> responses, PlantEntity plant) {
        return responses.stream()
                .filter(response -> response.id().equals(plant.id()))
                .findFirst()
                .orElseThrow();
    }

    private List<Long> sensorIds(PlantResponse response) {
        return response.sensors().stream().map(SensorResponse::id).toList();
    }
}
