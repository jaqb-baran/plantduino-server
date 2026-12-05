package pl.baran.controller;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.*;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;
import io.micronaut.validation.Validated;
import pl.baran.controller.dto.req.PlantCreateRequest;
import pl.baran.controller.dto.res.ChartResponse;
import pl.baran.controller.dto.res.PlantResponse;
import pl.baran.domain.shared.SensorType;
import pl.baran.service.PlantChartService;
import pl.baran.service.PlantService;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Validated
@Controller("/api/plant")
public class PlantController {

    private final PlantService plantService;
    private final PlantChartService plantChartService;

    public PlantController(PlantService plantService, PlantChartService plantChartService) {
        this.plantService = plantService;
        this.plantChartService = plantChartService;
    }

    @Get
    public List<PlantResponse> getAllPlants() {
        return plantService.listPlants();
    }

    @Get("{plantId}/chart")
    @Secured(SecurityRule.IS_AUTHENTICATED)
    public ChartResponse getChart(@PathVariable Long plantId,
                                  @QueryValue SensorType sensorType,
                                  @QueryValue Long start,
                                  @QueryValue @Nullable Long stop,
                                  @QueryValue Integer maxReadings,
                                  @QueryValue @Nullable String strategy) {
        Instant startInstant = Instant.ofEpochMilli(start);
        Instant stopInstant = Optional.ofNullable(stop).map(Instant::ofEpochMilli).orElse(Instant.now());
        return plantChartService.getChart(plantId, sensorType, startInstant, stopInstant, maxReadings, strategy);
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
