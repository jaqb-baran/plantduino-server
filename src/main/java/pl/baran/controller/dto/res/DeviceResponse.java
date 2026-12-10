package pl.baran.controller.dto.res;

import io.micronaut.serde.annotation.Serdeable;

import java.util.List;

@Serdeable
public record DeviceResponse(Long id, String deviceKey, List<SensorResponse> sensors) {
}
