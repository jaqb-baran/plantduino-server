package pl.baran.controller.dto;

import pl.baran.domain.shared.SensorType;

public record SensorResponse(Long id, String sensorKey, SensorType sensorType) {
}
