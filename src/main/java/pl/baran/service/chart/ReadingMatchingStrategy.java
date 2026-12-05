package pl.baran.service.chart;

import pl.baran.domain.dto.SensorReadingPointDto;

import java.time.Instant;
import java.util.Iterator;
import java.util.List;

/**
 * Picks real readings that represent the calculated chart time slots.
 * Implementations are discovered as beans, so a new strategy only needs to be a {@code @Singleton}
 * with a unique {@link #name()}.
 */
public interface ReadingMatchingStrategy {

    /**
     * @return unique, lower-case identifier used to select the strategy in a request
     */
    String name();

    /**
     * @param slots    time slots in ascending order
     * @param readings real readings in ascending order of {@code recordedAt}, consumed once and lazily
     * @return matched readings in ascending order, each real reading returned at most once
     */
    List<SensorReadingPointDto> match(List<Instant> slots, Iterator<SensorReadingPointDto> readings);

    default List<SensorReadingPointDto> match(List<Instant> slots, List<SensorReadingPointDto> readings) {
        return match(slots, readings.iterator());
    }
}
