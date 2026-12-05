package pl.baran.controller.dto.res;

import io.micronaut.serde.annotation.Serdeable;

import java.time.Instant;

@Serdeable
public record ChartPointResponse(Instant recordedAt, Double value) {
}
