package pl.baran.service;

import org.junit.jupiter.api.Test;
import pl.baran.domain.dto.ToBeSavedTelemetryReadingDto;
import pl.baran.domain.shared.SensorType;
import pl.baran.exception.BadRequesException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TelemetryPayloadParserTest {

    @Test
    void parse_whenSingleValidLine_returnsOneReading() {
        //given
        String payload = "soil_moisture:soil:42.5";

        //when
        List<ToBeSavedTelemetryReadingDto> result = TelemetryPayloadParser.parse(payload);

        //then
        assertEquals(List.of(new ToBeSavedTelemetryReadingDto(SensorType.fromString("soil_moisture"), "soil", 42.5)), result);
    }

    @Test
    void parse_whenMultipleValidLines_returnsReadingsInOrder() {
        //given
        String payload = "soil_moisture:soil:10\ntemperature:temp:21.5\nhumidity:humidity:50";

        //when
        List<ToBeSavedTelemetryReadingDto> result = TelemetryPayloadParser.parse(payload);

        //then
        assertEquals(List.of(
                new ToBeSavedTelemetryReadingDto(SensorType.fromString("soil_moisture"), "soil", 10.0),
                new ToBeSavedTelemetryReadingDto(SensorType.fromString("temperature"), "temp", 21.5),
                new ToBeSavedTelemetryReadingDto(SensorType.fromString("humidity"), "humidity", 50.0)),
                result);
    }

    @Test
    void parse_whenLinesHaveWhitespaceAndBlankLines_trimsAndSkipsBlank() {
        //given
        String payload = "  soil_moisture:soil:10  \n\n   \r\n\ttemperature:temp:20\t\n";

        //when
        List<ToBeSavedTelemetryReadingDto> result = TelemetryPayloadParser.parse(payload);

        //then
        assertEquals(List.of(
                new ToBeSavedTelemetryReadingDto(SensorType.fromString("soil_moisture"), "soil", 10.0),
                new ToBeSavedTelemetryReadingDto(SensorType.fromString("temperature"), "temp", 20.0)), result);
    }

    @Test
    void parse_whenNegativeValue_parsesIt() {
        //given
        String payload = "temperature:temp:-5.5";

        //when
        List<ToBeSavedTelemetryReadingDto> result = TelemetryPayloadParser.parse(payload);

        //then
        assertEquals(List.of(new ToBeSavedTelemetryReadingDto(SensorType.fromString("temperature"), "temp", -5.5)), result);
    }

    @Test
    void parse_whenLineHasMoreThanTwoParts_ignoresExtraParts() {
        //given
        String payload = "soil_moisture:soil:10:extra";

        //when
        List<ToBeSavedTelemetryReadingDto> result = TelemetryPayloadParser.parse(payload);

        //then
        assertEquals(List.of(new ToBeSavedTelemetryReadingDto(SensorType.fromString("soil_moisture"), "soil", 10.0)), result);
    }

    @Test
    void parse_whenValueIsNotNumber_skipsLine() {
        //given
        String payload = "soil_moisture:soil:abc\ntemperature:temp:20";

        //when
        List<ToBeSavedTelemetryReadingDto> result = TelemetryPayloadParser.parse(payload);

        //then
        assertEquals(List.of(new ToBeSavedTelemetryReadingDto(SensorType.fromString("temperature"), "temp", 20.0)), result);
    }

    @Test
    void parse_whenLineMissingValue_skipsLine() {
        //given
        String payload = "soil_moisture:soil\ntemperature:temp:20";

        //when
        List<ToBeSavedTelemetryReadingDto> result = TelemetryPayloadParser.parse(payload);

        //then
        assertEquals(List.of(new ToBeSavedTelemetryReadingDto(SensorType.fromString("temperature"), "temp", 20.0)), result);
    }

    @Test
    void parse_whenValueIsEmptyAfterSeparator_skipsLine() {
        //given
        String payload = "soil_moisture:soil:";

        //when
        List<ToBeSavedTelemetryReadingDto> result = TelemetryPayloadParser.parse(payload);

        //then
        assertTrue(result.isEmpty());
    }

    @Test
    void parse_whenAllLinesInvalid_returnsEmptyList() {
        //given
        String payload = "garbage\nsoil_moisture:soil:xyz";

        //when
        List<ToBeSavedTelemetryReadingDto> result = TelemetryPayloadParser.parse(payload);

        //then
        assertTrue(result.isEmpty());
    }

    @Test
    void parse_whenPayloadNull_throwsBadRequest() {
        //given
        String payload = null;

        //when
        BadRequesException exception = assertThrows(BadRequesException.class,
                () -> TelemetryPayloadParser.parse(payload));

        //then
        assertEquals("Telemetry payload must not be blank", exception.getMessage());
    }

    @Test
    void parse_whenPayloadEmpty_throwsBadRequest() {
        //given
        String payload = "";

        //when / then
        assertThrows(BadRequesException.class, () -> TelemetryPayloadParser.parse(payload));
    }

    @Test
    void parse_whenPayloadBlank_throwsBadRequest() {
        //given
        String payload = "   \n\t ";

        //when / then
        assertThrows(BadRequesException.class, () -> TelemetryPayloadParser.parse(payload));
    }
}
