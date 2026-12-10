package pl.baran.controller.dto.res;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;
import pl.baran.domain.shared.SensorType;

@Serdeable
public record SensorResponse(Long id, String sensorKey, SensorType sensorType, @Nullable LatestReadingResponse latestReading) {
}
