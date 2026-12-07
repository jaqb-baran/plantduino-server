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
import pl.baran.repository.TelemetryReadingRepository;
import pl.baran.domain.entity.TelemetryReadingEntity;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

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

    @Inject
    TelemetryReadingRepository telemetryReadingRepository;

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
        plantService.mapSensor(plant.getId(), first.getId());
        plantService.mapSensor(plant.getId(), second.getId());

        //when
        PlantResponse response = findResponse(plant);

        //then
        assertEquals(List.of(first.getId(), second.getId()), sensorIds(response).stream().sorted().toList());
    }

    @Test
    void listPlants_sensorsAreAssignedToCorrectPlants() {
        //given
        PlantEntity plantA = plantRepository.save(new PlantEntity("list-plant-a"));
        PlantEntity plantB = plantRepository.save(new PlantEntity("list-plant-b"));
        PlantEntity plantC = plantRepository.save(new PlantEntity("list-plant-c"));
        SensorEntity sensorA = createSensor("list-device-a", "list-sensor-a");
        SensorEntity sensorB = createSensor("list-device-b", "list-sensor-b");
        plantService.mapSensor(plantA.getId(), sensorA.getId());
        plantService.mapSensor(plantB.getId(), sensorB.getId());

        //when
        List<PlantResponse> responses = plantService.listPlants();

        //then
        assertEquals(List.of(sensorA.getId()), sensorIds(findResponse(responses, plantA)));
        assertEquals(List.of(sensorB.getId()), sensorIds(findResponse(responses, plantB)));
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
        assertTrue(ids.contains(plantA.getId()));
        assertTrue(ids.contains(plantB.getId()));
    }

    @Test
    void listPlants_returnsLatestReadingOfAssignedSensors() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("list-plant-readings"));
        SensorEntity sensor = createSensor("list-device-readings", "list-sensor-readings");
        SensorEntity noReadings = createSensor("list-device-readings-2", "list-sensor-readings-2");
        plantService.mapSensor(plant.getId(), sensor.getId());
        plantService.mapSensor(plant.getId(), noReadings.getId());
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        telemetryReadingRepository.save(new TelemetryReadingEntity(sensor, 1.0, now.minusSeconds(60)));
        telemetryReadingRepository.save(new TelemetryReadingEntity(sensor, 2.0, now));

        //when
        PlantResponse response = findResponse(plant);

        //then
        SensorResponse withReading = response.sensors().stream().filter(s -> s.id().equals(sensor.getId())).findFirst().orElseThrow();
        SensorResponse without = response.sensors().stream().filter(s -> s.id().equals(noReadings.getId())).findFirst().orElseThrow();
        assertEquals(2.0, withReading.latestReading().value());
        assertEquals(now, withReading.latestReading().recordedAt());
        assertNull(without.latestReading());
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
                .filter(response -> response.id().equals(plant.getId()))
                .findFirst()
                .orElseThrow();
    }

    private List<Long> sensorIds(PlantResponse response) {
        return response.sensors().stream().map(SensorResponse::id).toList();
    }
}
