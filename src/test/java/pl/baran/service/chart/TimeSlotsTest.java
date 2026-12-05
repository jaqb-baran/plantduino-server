package pl.baran.service.chart;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TimeSlotsTest {

    private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void periodMillis_spreadsSlotsOverWholeRange() {
        assertEquals(50_000, TimeSlots.periodMillis(START, START.plusSeconds(100), 3));
    }

    @Test
    void periodMillis_roundsUpToWholeMilliseconds() {
        // 100s over 3 intervals = 33333.33ms
        assertEquals(33_334, TimeSlots.periodMillis(START, START.plusSeconds(100), 4));
    }

    @Test
    void periodMillis_neverDropsBelowOneMillisecond() {
        assertEquals(1, TimeSlots.periodMillis(START, START.plusMillis(3), 1000));
    }

    @Test
    void periodMillis_singleSlot_coversWholeRange() {
        assertEquals(100_000, TimeSlots.periodMillis(START, START.plusSeconds(100), 1));
    }

    @Test
    void generate_includesStartAndStop() {
        List<Instant> slots = TimeSlots.generate(START, START.plusSeconds(100), 3);

        assertEquals(List.of(START, START.plusSeconds(50), START.plusSeconds(100)), slots);
    }

    @Test
    void generate_returnsExactlyRequestedNumberOfSlotsWhenRangeIsNotDivisible() {
        List<Instant> slots = TimeSlots.generate(START, START.plusSeconds(100), 4);

        assertEquals(List.of(START, START.plusMillis(33_333), START.plusMillis(66_667), START.plusSeconds(100)), slots);
    }

    @Test
    void generate_neverReturnsMoreSlotsThanMillisecondsInRange() {
        List<Instant> slots = TimeSlots.generate(START, START.plusMillis(3), 1000);

        assertEquals(List.of(START, START.plusMillis(1), START.plusMillis(2), START.plusMillis(3)), slots);
    }

    @Test
    void generate_singleSlot_isStart() {
        assertEquals(List.of(START), TimeSlots.generate(START, START.plusSeconds(100), 1));
    }

    @Test
    void rangeMillis_tooLargeRange_throws() {
        assertThrows(ArithmeticException.class,
                () -> TimeSlots.rangeMillis(Instant.ofEpochMilli(Long.MIN_VALUE), Instant.ofEpochMilli(Long.MAX_VALUE)));
    }
}
