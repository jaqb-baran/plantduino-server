package pl.baran.domain.dto;

import pl.baran.domain.shared.SensorType;

public record ToBeSavedTelemetryReadingDto(SensorType sensorType, String sensorKey, Double value) {
}
