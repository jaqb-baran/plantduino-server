package pl.baran.controller;

import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.*;
import io.micronaut.validation.Validated;
import pl.baran.controller.dto.req.PlantCreateRequest;
import pl.baran.controller.dto.res.PlantResponse;
import pl.baran.service.PlantService;

import java.util.List;

@Validated
@Controller("/api/plant")
public class PlantController {

    private final PlantService plantService;

    public PlantController(PlantService plantService) {
        this.plantService = plantService;
    }

    @Get
    public List<PlantResponse> getAllPlants() {
        return plantService.listPlants();
    }

    @Post
    @Status(HttpStatus.CREATED)
    public void createPlant(@Body PlantCreateRequest plantRequest) {
        plantService.createPlant(plantRequest);
    }

    @Delete("{plantId}")
    public void deletePlant(@PathVariable Long plantId) {
        plantService.deletePlant(plantId);
    }

    @Post("{plantId}/map-sensor/{sensorId}")
    public void mapSensor(@PathVariable Long plantId, @PathVariable Long sensorId) {
        plantService.mapSensor(plantId, sensorId);
    }

    @Delete("{plantId}/map-sensor/{sensorId}")
    public void unmapSensor(@PathVariable Long plantId, @PathVariable Long sensorId) {
        plantService.unmapSensor(plantId, sensorId);
    }

}
