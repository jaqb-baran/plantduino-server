package pl.baran.controller.dto.res;

import java.util.List;

public record PlantResponse(Long id, String name, List<SensorResponse> sensors) {
}
