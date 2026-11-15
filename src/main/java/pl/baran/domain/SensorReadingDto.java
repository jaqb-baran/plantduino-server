package pl.baran.domain;

public record SensorReadingDto(SensorType sensorType, String sensorKey, Double value) {
}
