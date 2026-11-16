package pl.baran.controller.dto.res;

import java.time.Instant;

public record LatestReadingResponse(Double value, Instant recordedAt) {
}
