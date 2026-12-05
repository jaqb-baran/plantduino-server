package pl.baran.service.chart;

import jakarta.inject.Singleton;
import pl.baran.domain.dto.SensorReadingPointDto;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;

/**
 * Calculates one point per time slot. Every slot owns the part of the time axis that is closer to it than to
 * any other slot, and its value is the mean of all the readings recorded in that part.
 * A slot without readings is linearly interpolated (by time) between the nearest slots that have a value,
 * so a single missing slot lands exactly in the middle of its neighbours. Empty slots after the last value
 * repeat it (the closest neighbour), empty slots before the first value are left out.
 * The returned points are located at the slots, they are not real readings.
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
        List<Instant> slotsToFill = new ArrayList<>();
        SensorReadingPointDto lastKnown = null;
        for (SlotBucket bucket : buckets.values()) {
            if (bucket.isEmpty()) {
                // nothing to interpolate from before the first value
                if (lastKnown != null) {
                    slotsToFill.add(bucket.slot());
                }
                continue;
            }
            SensorReadingPointDto known = new SensorReadingPointDto(bucket.mean(), bucket.slot());
            for (Instant slotToFill : slotsToFill) {
                points.add(interpolate(lastKnown, known, slotToFill));
            }
            slotsToFill.clear();
            points.add(known);
            lastKnown = known;
        }
        // nothing to interpolate to after the last value, so the closest neighbour is repeated
        for (Instant slotToFill : slotsToFill) {
            points.add(new SensorReadingPointDto(lastKnown.readingValue(), slotToFill));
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
            Instant lowerBoundary = previous == null ? Instant.MIN : previous.plus(Duration.between(previous, slot).dividedBy(2));
            buckets.put(lowerBoundary, new SlotBucket(slot));
            previous = slot;
        }
        return buckets;
    }

    private static SensorReadingPointDto interpolate(SensorReadingPointDto from, SensorReadingPointDto to, Instant at) {
        double span = Duration.between(from.recordedAt(), to.recordedAt()).toNanos();
        double elapsed = Duration.between(from.recordedAt(), at).toNanos();
        return new SensorReadingPointDto(from.readingValue() + (to.readingValue() - from.readingValue()) * elapsed / span, at);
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
