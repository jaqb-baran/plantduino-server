package pl.baran.controller.dto.res;

import pl.baran.domain.shared.SensorType;

public record SensorResponse(Long id, String sensorKey, SensorType sensorType) {
}
