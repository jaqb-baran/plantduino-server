package pl.baran.controller.dto.res;

import io.micronaut.serde.annotation.Serdeable;

import java.time.Instant;

@Serdeable
public record LatestReadingResponse(Double value, Instant recordedAt) {
}
