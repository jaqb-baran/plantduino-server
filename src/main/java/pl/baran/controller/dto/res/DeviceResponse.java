package pl.baran.controller.dto.res;

import java.util.List;

public record DeviceResponse(Long id, String deviceKey, List<SensorResponse> sensors) {
}
