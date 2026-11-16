package pl.baran.domain.dto;

import io.micronaut.core.annotation.Introspected;

import java.time.Instant;

@Introspected
public record SensorLatestReadingDto(Long sensorId, Double readingValue, Instant recordedAt) {
}
