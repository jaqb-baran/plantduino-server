package pl.baran.controller.dto;

import java.util.List;

public record PlantResponse(Long id, String name, List<SensorResponse> sensors) {
}
