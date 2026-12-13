package pl.baran.service.chart;

import org.junit.jupiter.api.Test;
import pl.baran.domain.dto.SensorReadingPointDto;
import pl.baran.exception.BadRequesException;

import java.time.Instant;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ClosestReadingMatchingStrategyTest {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    private final ClosestReadingMatchingStrategy strategy = new ClosestReadingMatchingStrategy();

    @Test
    void match_picksReadingClosestToEachSlot() {
        List<Instant> slots = List.of(at(0), at(50), at(100));
        List<SensorReadingPointDto> readings = List.of(reading(1.0, 2), reading(2.0, 45), reading(3.0, 60), reading(4.0, 99));

        List<SensorReadingPointDto> matched = strategy.match(slots, readings);

        assertEquals(List.of(1.0, 2.0, 4.0), values(matched));
    }

    @Test
    void match_tieGoesToEarlierReading() {
        List<SensorReadingPointDto> matched = strategy.match(List.of(at(50)), List.of(reading(1.0, 40), reading(2.0, 60)));

        assertEquals(List.of(1.0), values(matched));
    }

    @Test
    void match_readingsOnBoundaryBelongToLaterSlot() {
        List<Instant> slots = List.of(at(0), at(10), at(20), at(30));

        List<SensorReadingPointDto> matched = strategy.match(slots, List.of(reading(1.0, 5), reading(2.0, 28)));

        assertEquals(Arrays.asList(null, 1.0, null, 2.0), values(matched));
        assertEquals(slots, matched.stream().map(SensorReadingPointDto::recordedAt).toList());
    }

    @Test
    void match_moreSlotsThanReadings_returnsNullForEmptySlots() {
        List<Instant> slots = List.of(at(0), at(10), at(20), at(30), at(40), at(50));
        List<SensorReadingPointDto> readings = List.of(reading(1.0, 0), reading(2.0, 25), reading(3.0, 50));

        assertEquals(Arrays.asList(1.0, null, null, 2.0, null, 3.0), values(strategy.match(slots, readings)));
    }

    @Test
    void match_noReadings_returnsNullForEverySlot() {
        List<Instant> slots = List.of(at(0), at(10));
        List<SensorReadingPointDto> matched = strategy.match(slots, List.of());
        assertEquals(Arrays.asList(null, null), values(matched));
        assertEquals(slots, matched.stream().map(SensorReadingPointDto::recordedAt).toList());
    }

    @Test
    void match_leadingAndTrailingSlotsWithoutReadingsAreNull() {
        List<Instant> slots = List.of(at(0), at(10), at(20), at(30), at(40));

        List<SensorReadingPointDto> matched = strategy.match(slots, List.of(reading(1.0, 19)));

        assertEquals(Arrays.asList(null, null, 1.0, null, null), values(matched));
        assertEquals(slots, matched.stream().map(SensorReadingPointDto::recordedAt).toList());
    }

    @Test
    void match_noSlots_returnsEmpty() {
        assertTrue(strategy.match(List.of(), List.of(reading(1.0, 0))).isEmpty());
    }

    @Test
    void match_readingsWithIdenticalTimestamps_keepsTheFirstOne() {
        List<SensorReadingPointDto> matched = strategy.match(List.of(at(0)), List.of(reading(1.0, 0), reading(2.0, 0)));

        assertEquals(List.of(1.0), values(matched));
    }

    @Test
    void match_acceptsReadingsFromIterator() {
        List<Instant> slots = List.of(at(0), at(50), at(100));
        List<SensorReadingPointDto> readings = List.of(reading(1.0, 2), reading(2.0, 45), reading(3.0, 60), reading(4.0, 99));

        List<SensorReadingPointDto> matched = strategy.match(slots, readings.stream().iterator());

        assertEquals(List.of(1.0, 2.0, 4.0), values(matched));
    }

    @Test
    void registry_resolvesByNameCaseInsensitivelyAndDefaultsToClosest() {
        ReadingMatchingStrategies registry = new ReadingMatchingStrategies(List.of(strategy));

        assertSame(strategy, registry.resolve(null));
        assertSame(strategy, registry.resolve(" "));
        assertSame(strategy, registry.resolve("CLOSEST"));
    }

    @Test
    void registry_picksCustomStrategyRegisteredNextToDefault() {
        ReadingMatchingStrategy first = new ReadingMatchingStrategy() {
            @Override
            public String name() {
                return "first";
            }

            @Override
            public List<SensorReadingPointDto> match(List<Instant> slots, Iterator<SensorReadingPointDto> readings) {
                return readings.hasNext() ? List.of(readings.next()) : List.of();
            }
        };
        ReadingMatchingStrategies registry = new ReadingMatchingStrategies(List.of(strategy, first));

        assertSame(first, registry.resolve("first"));
        assertSame(strategy, registry.resolve(null));
    }

    @Test
    void registry_unknownStrategy_isBadRequest() {
        ReadingMatchingStrategies registry = new ReadingMatchingStrategies(List.of(strategy));

        assertThrows(BadRequesException.class, () -> registry.resolve("nope"));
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
}
