package pl.baran.controller.dto.res;

import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

@Serdeable
public record PlantResponse(Long id, String name, List<SensorResponse> sensors) {
}
