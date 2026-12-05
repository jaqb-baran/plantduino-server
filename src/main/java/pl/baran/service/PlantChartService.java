package pl.baran.service;

import jakarta.inject.Singleton;
import jakarta.transaction.Transactional;
import pl.baran.controller.dto.res.ChartPointResponse;
import pl.baran.controller.dto.res.ChartResponse;
import pl.baran.domain.dto.SensorReadingPointDto;
import pl.baran.domain.shared.SensorType;
import pl.baran.exception.BadRequesException;
import pl.baran.exception.NotFoundException;
import pl.baran.repository.PlantRepository;
import pl.baran.repository.TelemetryReadingRepository;
import pl.baran.service.chart.ReadingMatchingStrategies;
import pl.baran.service.chart.ReadingMatchingStrategy;
import pl.baran.service.chart.TimeSlots;

import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

@Singleton
public class PlantChartService {

    public static final int MAX_READINGS_LIMIT = 10_000;

    private final PlantRepository plantRepository;
    private final TelemetryReadingRepository telemetryReadingRepository;
    private final ReadingMatchingStrategies matchingStrategies;

    public PlantChartService(PlantRepository plantRepository,
                             TelemetryReadingRepository telemetryReadingRepository,
                             ReadingMatchingStrategies matchingStrategies) {
        this.plantRepository = plantRepository;
        this.telemetryReadingRepository = telemetryReadingRepository;
        this.matchingStrategies = matchingStrategies;
    }

    /**
     * The readings are read from a database cursor and matched one by one, so memory use depends on
     * {@code maxReadings} instead of on the number of readings stored in the range.
     * The transaction keeps the connection open while the cursor is being consumed.
     *
     * @param stop     end of the range, defaults to now
     * @param strategy name of the matching strategy, defaults to "closest"
     */
    @Transactional
    public ChartResponse getChart(Long plantId, SensorType sensorType, Instant start, Instant stop, int maxReadings, String strategy) {
        ReadingMatchingStrategy matchingStrategy = validateRequest(plantId, start, stop, maxReadings, strategy);

        List<SensorReadingPointDto> matched;
        try (Stream<SensorReadingPointDto> readings = telemetryReadingRepository.streamPlantReadingsBySensorType(plantId, sensorType.name(), start, stop)) {
            matched = matchingStrategy.match(TimeSlots.generate(start, stop, maxReadings), readings.iterator());
        }

        return toResponse(plantId, sensorType, start, stop, maxReadings, matched);
    }

    private ReadingMatchingStrategy validateRequest(Long plantId, Instant start, Instant stop, int maxReadings, String strategy) {
        validate(start, stop, maxReadings);

        ReadingMatchingStrategy matchingStrategy = matchingStrategies.resolve(strategy);
        plantRepository.findById(plantId).orElseThrow(() -> new NotFoundException("Plant not found: " + plantId));
        return matchingStrategy;
    }

    private static ChartResponse toResponse(Long plantId, SensorType sensorType, Instant start, Instant stop, int maxReadings,
                                            List<SensorReadingPointDto> matched) {
        List<ChartPointResponse> points = matched.stream()
                .map(reading -> new ChartPointResponse(reading.recordedAt(), reading.readingValue()))
                .toList();

        return new ChartResponse(plantId, sensorType, start, stop, TimeSlots.periodMillis(start, stop, maxReadings), points);
    }

    private static void validate(Instant start, Instant stop, int maxReadings) {
        if (maxReadings < 1 || maxReadings > MAX_READINGS_LIMIT) {
            throw new BadRequesException("maxReadings must be between 1 and " + MAX_READINGS_LIMIT);
        }
        if (!start.isBefore(stop)) {
            throw new BadRequesException("start must be before stop");
        }
        try {
            TimeSlots.rangeMillis(start, stop);
        } catch (ArithmeticException e) {
            throw new BadRequesException("Requested time range is too large");
        }
    }
}
