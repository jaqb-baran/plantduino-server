package pl.baran.service.chart;

import jakarta.inject.Singleton;
import pl.baran.domain.dto.SensorReadingPointDto;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;

/**
 * Calculates one point per time slot. Every slot owns the part of the time axis that is closer to it than to
 * any other slot, and its value is the mean of all the readings recorded in that part.
 * Slots without readings have null values. The returned points are located at the slots.
 */
@Singleton
public class MeanInterpolatingReadingMatchingStrategy implements ReadingMatchingStrategy {

    public static final String NAME = "mean";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public List<SensorReadingPointDto> match(List<Instant> slots, Iterator<SensorReadingPointDto> readings) {
        NavigableMap<Instant, SlotBucket> buckets = bucketsByLowerBoundary(slots);
        if (buckets.isEmpty()) {
            return List.of();
        }
        // a reading exactly on a boundary belongs to the later slot
        readings.forEachRemaining(reading ->
                buckets.floorEntry(reading.recordedAt()).getValue().add(reading.readingValue()));

        List<SensorReadingPointDto> points = new ArrayList<>();
        for (SlotBucket bucket : buckets.values()) {
            points.add(new SensorReadingPointDto(bucket.isEmpty() ? null : bucket.mean(), bucket.slot()));
        }
        return points;
    }

    /**
     * Every slot is keyed by the middle between it and the previous slot, the first one by the smallest instant,
     * so the bucket of a reading is the floor entry of its timestamp.
     */
    private static NavigableMap<Instant, SlotBucket> bucketsByLowerBoundary(List<Instant> slots) {
        NavigableMap<Instant, SlotBucket> buckets = new TreeMap<>();
        Instant previous = null;
        for (Instant slot : slots) {
            Instant lowerBoundary = previous == null ? Instant.MIN : TimeSlots.boundary(previous, slot);
            buckets.put(lowerBoundary, new SlotBucket(slot));
            previous = slot;
        }
        return buckets;
    }

    private static final class SlotBucket {

        private final Instant slot;
        private double sum;
        private int count;

        private SlotBucket(Instant slot) {
            this.slot = slot;
        }

        void add(double value) {
            sum += value;
            count++;
        }

        boolean isEmpty() {
            return count == 0;
        }

        double mean() {
            return sum / count;
        }

        Instant slot() {
            return slot;
        }
    }
}
