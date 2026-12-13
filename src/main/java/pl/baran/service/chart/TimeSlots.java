package pl.baran.service.chart;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public final class TimeSlots {

    private TimeSlots() {
    }

    /**
     * @throws ArithmeticException if the range does not fit in milliseconds
     */
    public static long rangeMillis(Instant start, Instant stop) {
        return Math.subtractExact(stop.toEpochMilli(), start.toEpochMilli());
    }

    /**
     * Distance between neighbouring slots (rounded up to whole milliseconds, at least 1) that fits
     * {@code maxSlots} slots between {@code start} and {@code stop}.
     */
    public static long periodMillis(Instant start, Instant stop, int maxSlots) {
        long rangeMillis = rangeMillis(start, stop);
        long intervals = Math.max(1L, slotCount(rangeMillis, maxSlots));
        return Math.max(1L, Math.ceilDiv(rangeMillis, intervals));
    }

    /**
     * Evenly spaced slots covering {@code start} to {@code stop} inclusive. There are at most {@code maxSlots}
     * of them, and never more than there are distinct milliseconds in the range. A single slot is {@code start}.
     */
    public static List<Instant> generate(Instant start, Instant stop, int maxSlots) {
        long rangeMillis = rangeMillis(start, stop);
        int slotCount = slotCount(rangeMillis, maxSlots);
        if (slotCount == 0) {
            return List.of(start);
        }

        double stepMillis = (double) rangeMillis / (slotCount);

        Stream<Instant> beforeStop = IntStream.range(0, slotCount)
                .mapToObj(slot -> start.plusMillis(Math.round(slot * stepMillis)));

        return Stream.concat(beforeStop, Stream.of(stop)).toList();
    }

    /**
     * The midpoint belongs to the later slot.
     */
    static Instant boundary(Instant earlier, Instant later) {
        return earlier.plus(Duration.between(earlier, later).dividedBy(2));
    }

    private static int slotCount(long rangeMillis, int maxSlots) {
        return (int) Math.clamp(maxSlots, 1L, rangeMillis + 1) - 1;
    }
}
