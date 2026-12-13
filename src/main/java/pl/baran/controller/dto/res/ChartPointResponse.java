package pl.baran.controller.dto.res;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.micronaut.serde.annotation.Serdeable;

import java.time.Instant;

@Serdeable
public record ChartPointResponse(Instant recordedAt, @JsonInclude(JsonInclude.Include.ALWAYS) Double value) {
}
