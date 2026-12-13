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
        plantService.mapSensor(plant.getId(), sensor.getId());

        //then
        List<PlantSensorAssignmentEntity> assignments = assignmentsOf(plant, sensor);
        assertEquals(1, assignments.size());
        assertNotNull(assignments.getFirst().getId());
        assertNotNull(assignments.getFirst().getValidFrom());
        assertNull(assignments.getFirst().getValidTo());
    }

    @Test
    void deletePlant_removesPlantTogetherWithItsAssignments() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("plant-delete"));
        SensorEntity sensor = createSensor("device-delete", "sensor-delete");
        plantService.mapSensor(plant.getId(), sensor.getId());

        //when
        plantService.deletePlant(plant.getId());

        //then
        assertTrue(plantRepository.findById(plant.getId()).isEmpty());
        assertTrue(assignmentsOf(plant, sensor).isEmpty());
    }

    @Test
    void mapSensor_calledAgain_closesPreviousAssignmentAndOpensNewOne() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("plant-remap"));
        SensorEntity sensor = createSensor("device-remap", "sensor-remap");

        //when
        plantService.mapSensor(plant.getId(), sensor.getId());
        plantService.mapSensor(plant.getId(), sensor.getId());

        //then
        List<PlantSensorAssignmentEntity> assignments = assignmentsOf(plant, sensor);
        assertEquals(2, assignments.size());
        PlantSensorAssignmentEntity closed = assignments.get(0);
        PlantSensorAssignmentEntity open = assignments.get(1);
        assertNotNull(closed.getValidTo());
        assertFalse(closed.getValidTo().isBefore(closed.getValidFrom()));
        assertNull(open.getValidTo());
    }

    @Test
    void mapSensor_calledThreeTimes_leavesExactlyOneOpenAssignment() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("plant-triple"));
        SensorEntity sensor = createSensor("device-triple", "sensor-triple");

        //when
        plantService.mapSensor(plant.getId(), sensor.getId());
        plantService.mapSensor(plant.getId(), sensor.getId());
        plantService.mapSensor(plant.getId(), sensor.getId());

        //then
        List<PlantSensorAssignmentEntity> assignments = assignmentsOf(plant, sensor);
        assertEquals(3, assignments.size());
        assertEquals(1, assignments.stream()
                .filter(assigment -> assigment.getValidTo() == null)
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
        plantService.mapSensor(otherPlant.getId(), sensor.getId());
        plantService.mapSensor(plant.getId(), otherSensor.getId());
        plantService.mapSensor(plant.getId(), sensor.getId());

        //then
        assertNull(assignmentsOf(otherPlant, sensor).getFirst().getValidTo());
        assertNull(assignmentsOf(plant, otherSensor).getFirst().getValidTo());
        assertEquals(1, assignmentsOf(plant, sensor).size());
    }

    @Test
    void mapSensor_unknownPlant_throwsAndPersistsNothing() {
        //given
        SensorEntity sensor = createSensor("device-no-plant", "sensor-no-plant");
        long before = assignmentRepository.count();

        //when
        assertThrows(NoSuchElementException.class, () -> plantService.mapSensor(-1L, sensor.getId()));

        //then
        assertEquals(before, assignmentRepository.count());
    }

    @Test
    void mapSensor_unknownSensor_throwsAndPersistsNothing() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("plant-no-sensor"));
        long before = assignmentRepository.count();

        //when
        assertThrows(NoSuchElementException.class, () -> plantService.mapSensor(plant.getId(), -1L));

        //then
        assertEquals(before, assignmentRepository.count());
    }

    @Test
    void unmapSensor_closesOpenAssignment() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("plant-unmap"));
        SensorEntity sensor = createSensor("device-unmap", "sensor-unmap");
        plantService.mapSensor(plant.getId(), sensor.getId());

        //when
        plantService.unmapSensor(plant.getId(), sensor.getId());

        //then
        List<PlantSensorAssignmentEntity> assignments = assignmentsOf(plant, sensor);
        assertEquals(1, assignments.size());
        assertNotNull(assignments.getFirst().getValidTo());
        assertFalse(assignments.getFirst().getValidTo().isBefore(assignments.getFirst().getValidFrom()));
    }

    @Test
    void unmapSensor_notMapped_doesNothing() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("plant-unmap-none"));
        SensorEntity sensor = createSensor("device-unmap-none", "sensor-unmap-none");

        //when
        plantService.unmapSensor(plant.getId(), sensor.getId());

        //then
        assertTrue(assignmentsOf(plant, sensor).isEmpty());
    }

    @Test
    void unmapSensor_calledTwice_doesNotChangeClosedAssignment() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("plant-unmap-twice"));
        SensorEntity sensor = createSensor("device-unmap-twice", "sensor-unmap-twice");
        plantService.mapSensor(plant.getId(), sensor.getId());
        plantService.unmapSensor(plant.getId(), sensor.getId());
        var closedAt = assignmentsOf(plant, sensor).getFirst().getValidTo();

        //when
        plantService.unmapSensor(plant.getId(), sensor.getId());

        //then
        List<PlantSensorAssignmentEntity> assignments = assignmentsOf(plant, sensor);
        assertEquals(1, assignments.size());
        assertEquals(closedAt, assignments.getFirst().getValidTo());
    }

    @Test
    void unmapSensor_afterRemap_leavesNoOpenAssignment() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("plant-unmap-remap"));
        SensorEntity sensor = createSensor("device-unmap-remap", "sensor-unmap-remap");
        plantService.mapSensor(plant.getId(), sensor.getId());
        plantService.mapSensor(plant.getId(), sensor.getId());

        //when
        plantService.unmapSensor(plant.getId(), sensor.getId());

        //then
        List<PlantSensorAssignmentEntity> assignments = assignmentsOf(plant, sensor);
        assertEquals(2, assignments.size());
        assertTrue(assignments.stream().allMatch(assignment -> assignment.getValidTo() != null));
    }

    @Test
    void unmapSensor_doesNotAffectOtherPlantsOrSensors() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("plant-unmap-main"));
        PlantEntity otherPlant = plantRepository.save(new PlantEntity("plant-unmap-other"));
        SensorEntity sensor = createSensor("device-unmap-iso", "sensor-unmap-main");
        SensorEntity otherSensor = createSensor("device-unmap-iso-2", "sensor-unmap-other");
        plantService.mapSensor(plant.getId(), sensor.getId());
        plantService.mapSensor(otherPlant.getId(), sensor.getId());
        plantService.mapSensor(plant.getId(), otherSensor.getId());

        //when
        plantService.unmapSensor(plant.getId(), sensor.getId());

        //then
        assertNotNull(assignmentsOf(plant, sensor).getFirst().getValidTo());
        assertNull(assignmentsOf(otherPlant, sensor).getFirst().getValidTo());
        assertNull(assignmentsOf(plant, otherSensor).getFirst().getValidTo());
    }

    @Test
    void unmapSensor_unknownPlant_throws() {
        //given
        SensorEntity sensor = createSensor("device-unmap-no-plant", "sensor-unmap-no-plant");

        //when / then
        assertThrows(NoSuchElementException.class, () -> plantService.unmapSensor(-1L, sensor.getId()));
    }

    @Test
    void unmapSensor_unknownSensor_throws() {
        //given
        PlantEntity plant = plantRepository.save(new PlantEntity("plant-unmap-no-sensor"));

        //when / then
        assertThrows(NoSuchElementException.class, () -> plantService.unmapSensor(plant.getId(), -1L));
    }

    private SensorEntity createSensor(String deviceKey, String sensorKey) {
        DeviceEntity device = deviceRepository.save(new DeviceEntity(deviceKey));
        return sensorRepository.save(new SensorEntity(device, sensorKey, SensorType.SOIL_MOISTURE));
    }

    private List<PlantSensorAssignmentEntity> assignmentsOf(PlantEntity plant, SensorEntity sensor) {
        return testAssignmentRepository.findByPlantAndSensorOrderById(plant, sensor);
    }
}
