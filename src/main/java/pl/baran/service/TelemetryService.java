package pl.baran.service;

import jakarta.inject.Singleton;
import pl.baran.controller.dto.res.LatestReadingResponse;
import pl.baran.domain.dto.LatestPesistedTelemetryReadingDto;
import pl.baran.repository.TelemetryReadingRepository;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

@Singleton
public class TelemetryService {

    private final TelemetryReadingRepository telemetryReadingRepository;

    public TelemetryService(TelemetryReadingRepository telemetryReadingRepository) {
        this.telemetryReadingRepository = telemetryReadingRepository;
    }

    public Map<Long, LatestReadingResponse> findLatestReadings(Collection<Long> sensorIds) {
        Map<Long, LatestReadingResponse> result = new HashMap<>();
        if (sensorIds.isEmpty()) {
            return result;
        }
        for (LatestPesistedTelemetryReadingDto reading : telemetryReadingRepository.findLatestReadingsBySensorIds(sensorIds)) {
            result.putIfAbsent(reading.sensorId(), new LatestReadingResponse(reading.readingValue(), reading.recordedAt()));
        }
        return result;
    }
}
