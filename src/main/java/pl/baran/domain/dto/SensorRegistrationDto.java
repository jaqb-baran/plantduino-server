package pl.baran.domain.dto;

import pl.baran.domain.shared.SensorType;

public record SensorRegistrationDto(String sensorId, SensorType sensorType) {
}
