package pl.baran.service.chart;

import org.junit.jupiter.api.Test;
import pl.baran.domain.dto.SensorReadingPointDto;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MeanInterpolatingReadingMatchingStrategyTest {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    private final MeanInterpolatingReadingMatchingStrategy strategy = new MeanInterpolatingReadingMatchingStrategy();

    @Test
    void match_averagesReadingsFallingIntoTheSlot() {
        // given
        List<Instant> slots = List.of(at(0), at(100));
        List<SensorReadingPointDto> readings = List.of(reading(1.0, 0), reading(3.0, 40), reading(10.0, 60), reading(20.0, 100));

        // when
        List<SensorReadingPointDto> matched = strategy.match(slots, readings);

        // then
        assertEquals(List.of(at(0), at(100)), times(matched));
        assertEquals(List.of(2.0, 15.0), values(matched));
    }

    @Test
    void match_readingOnBoundaryBelongsToLaterSlot() {
        // given
        List<Instant> slots = List.of(at(0), at(100));
        List<SensorReadingPointDto> readings = List.of(reading(1.0, 0), reading(5.0, 50));

        // when
        List<SensorReadingPointDto> matched = strategy.match(slots, readings);

        // then
        assertEquals(List.of(1.0, 5.0), values(matched));
    }

    @Test
    void match_emptySlotBetweenReadingsIsNull() {
        // given
        List<Instant> slots = List.of(at(0), at(10), at(20));
        List<SensorReadingPointDto> readings = List.of(reading(2.0, 0), reading(6.0, 20));

        // when
        List<SensorReadingPointDto> matched = strategy.match(slots, readings);

        // then
        assertEquals(slots, times(matched));
        assertEquals(Arrays.asList(2.0, null, 6.0), values(matched));
    }

    @Test
    void match_severalEmptySlotsAreNull() {
        // given
        List<Instant> slots = List.of(at(0), at(10), at(20), at(30), at(40));
        List<SensorReadingPointDto> readings = List.of(reading(0.0, 0), reading(8.0, 40));

        // when
        List<SensorReadingPointDto> matched = strategy.match(slots, readings);

        // then
        assertEquals(Arrays.asList(0.0, null, null, null, 8.0), values(matched));
    }

    @Test
    void match_unevenlySpacedEmptySlotIsNull() {
        // given
        List<Instant> slots = List.of(at(0), at(10), at(40));
        List<SensorReadingPointDto> readings = List.of(reading(0.0, 0), reading(8.0, 40));

        // when
        List<SensorReadingPointDto> matched = strategy.match(slots, readings);

        // then
        assertEquals(Arrays.asList(0.0, null, 8.0), values(matched));
    }

    @Test
    void match_trailingEmptySlotsAreNull() {
        // given
        List<Instant> slots = List.of(at(0), at(10), at(20), at(30), at(40));
        List<SensorReadingPointDto> readings = List.of(reading(1.0, 0), reading(3.0, 11));

        // when
        List<SensorReadingPointDto> matched = strategy.match(slots, readings);

        // then
        assertEquals(slots, times(matched));
        assertEquals(Arrays.asList(1.0, 3.0, null, null, null), values(matched));
    }

    @Test
    void match_leadingAndTrailingEmptySlotsAreNull() {
        // given
        List<Instant> slots = List.of(at(0), at(10), at(20), at(30), at(40));
        List<SensorReadingPointDto> readings = List.of(reading(1.0, 19), reading(3.0, 21));

        // when
        List<SensorReadingPointDto> matched = strategy.match(slots, readings);

        // then
        assertEquals(slots, times(matched));
        assertEquals(Arrays.asList(null, null, 2.0, null, null), values(matched));
    }

    @Test
    void match_noReadings_returnsNullForEverySlot() {
        // given
        List<Instant> slots = List.of(at(0), at(10));

        // when
        List<SensorReadingPointDto> matched = strategy.match(slots, List.of());

        // then
        assertEquals(slots, times(matched));
        assertEquals(Arrays.asList(null, null), values(matched));
    }

    @Test
    void match_noSlots_returnsEmpty() {
        // given
        List<SensorReadingPointDto> readings = List.of(reading(1.0, 0));

        // when
        List<SensorReadingPointDto> matched = strategy.match(List.of(), readings);

        // then
        assertTrue(matched.isEmpty());
    }

    @Test
    void match_singleSlot_averagesEverything() {
        // given
        List<Instant> slots = List.of(at(0));
        List<SensorReadingPointDto> readings = List.of(reading(1.0, 0), reading(5.0, 30));

        // when
        List<SensorReadingPointDto> matched = strategy.match(slots, readings);

        // then
        assertEquals(List.of(3.0), values(matched));
    }

    @Test
    void match_acceptsReadingsFromIterator() {
        // given
        List<Instant> slots = List.of(at(0), at(10), at(20));
        List<SensorReadingPointDto> readings = List.of(reading(2.0, 0), reading(6.0, 20));

        // when
        List<SensorReadingPointDto> matched = strategy.match(slots, readings.stream().iterator());

        // then
        assertEquals(Arrays.asList(2.0, null, 6.0), values(matched));
    }

    @Test
    void registry_resolvesByName() {
        // given
        ReadingMatchingStrategies registry = new ReadingMatchingStrategies(List.of(new ClosestReadingMatchingStrategy(), strategy));

        // when
        ReadingMatchingStrategy resolved = registry.resolve("MEAN");

        // then
        assertSame(strategy, resolved);
    }

    private static Instant at(long seconds) {
        return T0.plusSeconds(seconds);
    }

    private static SensorReadingPointDto reading(double value, long seconds) {
        return new SensorReadingPointDto(value, at(seconds));
    }

    private static List<Double> values(List<SensorReadingPointDto> readings) {
        return readings.stream().map(SensorReadingPointDto::readingValue).toList();
    }

    private static List<Instant> times(List<SensorReadingPointDto> readings) {
        return readings.stream().map(SensorReadingPointDto::recordedAt).toList();
    }
}
