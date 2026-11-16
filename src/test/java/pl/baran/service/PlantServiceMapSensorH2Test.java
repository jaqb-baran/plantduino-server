package pl.baran.service;

import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import pl.baran.domain.entity.DeviceEntity;
import pl.baran.domain.entity.PlantEntity;
import pl.baran.domain.entity.PlantSensorAssignmentEntity;
import pl.baran.domain.entity.SensorEntity;
import pl.baran.domain.shared.SensorType;
import pl.baran.repository.DeviceRepository;
import pl.baran.repository.PlantRepository;
import pl.baran.repository.PlantSensorAssigmentRepository;
import pl.baran.repository.SensorRepository;

import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

@MicronautTest(environments = "test", transactional = false)
class PlantServiceMapSensorH2Test {

    @Inject
    PlantService plantService;

    @Inject
    DeviceRepository deviceRepository;

    @Inject
    SensorRepository sensorRepository;

    @Inject
    PlantRepository plantRepository;

    @Inject
    PlantSensorAssigmentRepository assignmentRepository;

    @Inject
    TestAssignmentRepository testAssignmentRepository;

    @Test
    void mapSensor_createsOpenAssignment() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("plant-create"));
        SensorEntity sensor = createSensor("device-create", "sensor-create");

        //when
        plantService.mapSensor(plant.id(), sensor.id());

        //then
        List<PlantSensorAssignmentEntity> assignments = assignmentsOf(plant, sensor);
        assertEquals(1, assignments.size());
        assertNotNull(assignments.getFirst().id());
        assertNotNull(assignments.getFirst().validFrom());
        assertNull(assignments.getFirst().validTo());
    }

    @Test
    void mapSensor_calledAgain_closesPreviousAssignmentAndOpensNewOne() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("plant-remap"));
        SensorEntity sensor = createSensor("device-remap", "sensor-remap");

        //when
        plantService.mapSensor(plant.id(), sensor.id());
        plantService.mapSensor(plant.id(), sensor.id());

        //then
        List<PlantSensorAssignmentEntity> assignments = assignmentsOf(plant, sensor);
        assertEquals(2, assignments.size());
        PlantSensorAssignmentEntity closed = assignments.get(0);
        PlantSensorAssignmentEntity open = assignments.get(1);
        assertNotNull(closed.validTo());
        assertFalse(closed.validTo().isBefore(closed.validFrom()));
        assertNull(open.validTo());
    }

    @Test
    void mapSensor_calledThreeTimes_leavesExactlyOneOpenAssignment() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("plant-triple"));
        SensorEntity sensor = createSensor("device-triple", "sensor-triple");

        //when
        plantService.mapSensor(plant.id(), sensor.id());
        plantService.mapSensor(plant.id(), sensor.id());
        plantService.mapSensor(plant.id(), sensor.id());

        //then
        List<PlantSensorAssignmentEntity> assignments = assignmentsOf(plant, sensor);
        assertEquals(3, assignments.size());
        assertEquals(1, assignments.stream()
                .filter(assigment -> assigment.validTo() == null)
                .count());
    }

    @Test
    void mapSensor_doesNotAffectOtherPlantsOrSensors() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("plant-main"));
        PlantEntity otherPlant = plantRepository.save(new PlantEntity("plant-other"));
        SensorEntity sensor = createSensor("device-iso", "sensor-main");
        SensorEntity otherSensor = createSensor("device-iso-2", "sensor-other");

        //when
        plantService.mapSensor(otherPlant.id(), sensor.id());
        plantService.mapSensor(plant.id(), otherSensor.id());
        plantService.mapSensor(plant.id(), sensor.id());

        //then
        assertNull(assignmentsOf(otherPlant, sensor).getFirst().validTo());
        assertNull(assignmentsOf(plant, otherSensor).getFirst().validTo());
        assertEquals(1, assignmentsOf(plant, sensor).size());
    }

    @Test
    void mapSensor_unknownPlant_throwsAndPersistsNothing() {
        //given
        SensorEntity sensor = createSensor("device-no-plant", "sensor-no-plant");
        long before = assignmentRepository.count();

        //when
        assertThrows(NoSuchElementException.class, () -> plantService.mapSensor(-1L, sensor.id()));

        //then
        assertEquals(before, assignmentRepository.count());
    }

    @Test
    void mapSensor_unknownSensor_throwsAndPersistsNothing() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("plant-no-sensor"));
        long before = assignmentRepository.count();

        //when
        assertThrows(NoSuchElementException.class, () -> plantService.mapSensor(plant.id(), -1L));

        //then
        assertEquals(before, assignmentRepository.count());
    }

    @Test
    void unmapSensor_closesOpenAssignment() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("plant-unmap"));
        SensorEntity sensor = createSensor("device-unmap", "sensor-unmap");
        plantService.mapSensor(plant.id(), sensor.id());

        //when
        plantService.unmapSensor(plant.id(), sensor.id());

        //then
        List<PlantSensorAssignmentEntity> assignments = assignmentsOf(plant, sensor);
        assertEquals(1, assignments.size());
        assertNotNull(assignments.getFirst().validTo());
        assertFalse(assignments.getFirst().validTo().isBefore(assignments.getFirst().validFrom()));
    }

    @Test
    void unmapSensor_notMapped_doesNothing() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("plant-unmap-none"));
        SensorEntity sensor = createSensor("device-unmap-none", "sensor-unmap-none");

        //when
        plantService.unmapSensor(plant.id(), sensor.id());

        //then
        assertTrue(assignmentsOf(plant, sensor).isEmpty());
    }

    @Test
    void unmapSensor_calledTwice_doesNotChangeClosedAssignment() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("plant-unmap-twice"));
        SensorEntity sensor = createSensor("device-unmap-twice", "sensor-unmap-twice");
        plantService.mapSensor(plant.id(), sensor.id());
        plantService.unmapSensor(plant.id(), sensor.id());
        var closedAt = assignmentsOf(plant, sensor).getFirst().validTo();

        //when
        plantService.unmapSensor(plant.id(), sensor.id());

        //then
        List<PlantSensorAssignmentEntity> assignments = assignmentsOf(plant, sensor);
        assertEquals(1, assignments.size());
        assertEquals(closedAt, assignments.getFirst().validTo());
    }

    @Test
    void unmapSensor_afterRemap_leavesNoOpenAssignment() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("plant-unmap-remap"));
        SensorEntity sensor = createSensor("device-unmap-remap", "sensor-unmap-remap");
        plantService.mapSensor(plant.id(), sensor.id());
        plantService.mapSensor(plant.id(), sensor.id());

        //when
        plantService.unmapSensor(plant.id(), sensor.id());

        //then
        List<PlantSensorAssignmentEntity> assignments = assignmentsOf(plant, sensor);
        assertEquals(2, assignments.size());
        assertTrue(assignments.stream().allMatch(assignment -> assignment.validTo() != null));
    }

    @Test
    void unmapSensor_doesNotAffectOtherPlantsOrSensors() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("plant-unmap-main"));
        PlantEntity otherPlant = plantRepository.save(new PlantEntity("plant-unmap-other"));
        SensorEntity sensor = createSensor("device-unmap-iso", "sensor-unmap-main");
        SensorEntity otherSensor = createSensor("device-unmap-iso-2", "sensor-unmap-other");
        plantService.mapSensor(plant.id(), sensor.id());
        plantService.mapSensor(otherPlant.id(), sensor.id());
        plantService.mapSensor(plant.id(), otherSensor.id());

        //when
        plantService.unmapSensor(plant.id(), sensor.id());

        //then
        assertNotNull(assignmentsOf(plant, sensor).getFirst().validTo());
        assertNull(assignmentsOf(otherPlant, sensor).getFirst().validTo());
        assertNull(assignmentsOf(plant, otherSensor).getFirst().validTo());
    }

    @Test
    void unmapSensor_unknownPlant_throws() {
        //given
        SensorEntity sensor = createSensor("device-unmap-no-plant", "sensor-unmap-no-plant");

        //when / then
        assertThrows(NoSuchElementException.class, () -> plantService.unmapSensor(-1L, sensor.id()));
    }

    @Test
    void unmapSensor_unknownSensor_throws() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("plant-unmap-no-sensor"));

        //when / then
        assertThrows(NoSuchElementException.class, () -> plantService.unmapSensor(plant.id(), -1L));
    }

    private SensorEntity createSensor(String deviceKey, String sensorKey) {
        DeviceEntity device = deviceRepository.save(new DeviceEntity(deviceKey));
        return sensorRepository.save(new SensorEntity(device, sensorKey, SensorType.SOIL_MOISTURE));
    }

    private List<PlantSensorAssignmentEntity> assignmentsOf(PlantEntity plant, SensorEntity sensor) {
        return testAssignmentRepository.findByPlantAndSensorOrderById(plant, sensor);
    }
}
