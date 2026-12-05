package pl.baran.service.chart;

import jakarta.inject.Singleton;
import pl.baran.domain.dto.SensorReadingPointDto;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

import static java.util.Optional.ofNullable;

/**
 * Matches every time slot with the reading closest in time (the earlier one wins a tie).
 * A reading matched by several slots is returned once, so asking for more resolution than the data has
 * simply returns all the readings that are available.
 */
@Singleton
public class ClosestReadingMatchingStrategy implements ReadingMatchingStrategy {

    public static final String NAME = "closest";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public List<SensorReadingPointDto> match(List<Instant> slots, Iterator<SensorReadingPointDto> readings) {
        List<SensorReadingPointDto> matched = new ArrayList<>();
        if (!readings.hasNext()) {
            return matched;
        }

        SensorReadingPointDto closest = readings.next();
        SensorReadingPointDto upcoming = nextOrNull(readings);
        SensorReadingPointDto lastAdded = null;
        for (Instant slot : slots) {
            // slots are ascending, so the closest reading never moves backwards
            while (isCloserTo(slot, upcoming, closest)) {
                closest = upcoming;
                upcoming = nextOrNull(readings);
            }
            if (closest != lastAdded) {
                matched.add(closest);
                lastAdded = closest;
            }
        }
        return matched;
    }

    private static SensorReadingPointDto nextOrNull(Iterator<SensorReadingPointDto> readings) {
        return readings.hasNext() ? readings.next() : null;
    }

    private static boolean isCloserTo(Instant slot, SensorReadingPointDto candidate, SensorReadingPointDto current) {
        return ofNullable(candidate)
                        .map(goodCandidate -> distance(goodCandidate, slot).compareTo(distance(current, slot)) < 0)
                        .orElse(false);
    }

    private static Duration distance(SensorReadingPointDto reading, Instant slot) {
        return Duration.between(reading.recordedAt(), slot).abs();
    }
}
