package pl.baran.service.chart;

import jakarta.inject.Singleton;
import pl.baran.domain.dto.SensorReadingPointDto;

import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;

/**
 * Picks the closest reading within each slot's midpoint-bounded interval (the earlier reading wins a tie).
 * Empty slots have a null value and points are located at their slots.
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
        NavigableMap<Instant, SlotBucket> buckets = new TreeMap<>();
        Instant previous = null;
        for (Instant slot : slots) {
            Instant lowerBoundary = previous == null ? Instant.MIN : TimeSlots.boundary(previous, slot);
            buckets.put(lowerBoundary, new SlotBucket(slot));
            previous = slot;
        }
        if (buckets.isEmpty()) {
            return List.of();
        }
        readings.forEachRemaining(reading -> buckets.floorEntry(reading.recordedAt()).getValue().add(reading));
        return buckets.values().stream().map(SlotBucket::point).toList();
    }

    private static Duration distance(SensorReadingPointDto reading, Instant slot) {
        return Duration.between(reading.recordedAt(), slot).abs();
    }

    private static final class SlotBucket {
        private final Instant slot;
        private SensorReadingPointDto closest;

        private SlotBucket(Instant slot) {
            this.slot = slot;
        }

        void add(SensorReadingPointDto reading) {
            if (closest == null || distance(reading, slot).compareTo(distance(closest, slot)) < 0) {
                closest = reading;
            }
        }

        SensorReadingPointDto point() {
            return new SensorReadingPointDto(closest == null ? null : closest.readingValue(), slot);
        }
    }
}
