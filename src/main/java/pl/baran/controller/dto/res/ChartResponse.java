package pl.baran.controller.dto.res;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.micronaut.serde.annotation.Serdeable;
import pl.baran.domain.shared.SensorType;

import java.time.Instant;
import java.util.List;

@Serdeable
public record ChartResponse(Long plantId,
                            SensorType sensorType,
                            Instant start,
                            Instant stop,
                            long periodMillis,
                            @JsonInclude(JsonInclude.Include.ALWAYS) List<ChartPointResponse> points) {
}
