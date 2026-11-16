package pl.baran.controller.dto.res;

import io.micronaut.core.annotation.Nullable;
import pl.baran.domain.shared.SensorType;

public record SensorResponse(Long id, String sensorKey, SensorType sensorType, @Nullable LatestReadingResponse latestReading) {
}
