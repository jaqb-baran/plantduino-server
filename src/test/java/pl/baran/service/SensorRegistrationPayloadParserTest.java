package pl.baran.service;

import org.junit.jupiter.api.Test;
import pl.baran.domain.dto.SensorRegistrationDto;
import pl.baran.domain.shared.SensorType;
import pl.baran.exception.BadRequesException;
import pl.baran.validation.Identifiers;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SensorRegistrationPayloadParserTest {

    @Test
    void parse_whenNullOrBlank_returnsEmptyList() {
        assertEquals(List.of(), SensorRegistrationPayloadParser.parse(null));
        assertEquals(List.of(), SensorRegistrationPayloadParser.parse("  \n "));
    }

    @Test
    void parse_whenSingleValidLine_returnsOneRegistration() {
        //when
        List<SensorRegistrationDto> result = SensorRegistrationPayloadParser.parse("soil_moisture:soil");

        //then
        assertEquals(List.of(new SensorRegistrationDto("soil", SensorType.SOIL_MOISTURE)), result);
    }

    @Test
    void parse_whenMultipleLinesWithWhitespaceAndBlanks_returnsRegistrationsInOrder() {
        //given
        String payload = " temperature : temp \n\nhumidity:hum\r\n";

        //when
        List<SensorRegistrationDto> result = SensorRegistrationPayloadParser.parse(payload);

        //then
        assertEquals(List.of(
                new SensorRegistrationDto("temp", SensorType.TEMPERATURE),
                new SensorRegistrationDto("hum", SensorType.HUMIDITY)), result);
    }

    @Test
    void parse_whenWrongPartsCount_throwsBadRequest() {
        assertThrows(BadRequesException.class, () -> SensorRegistrationPayloadParser.parse("temperature"));
        assertThrows(BadRequesException.class, () -> SensorRegistrationPayloadParser.parse("temperature:a:b"));
    }

    @Test
    void parse_whenInvalidSensorType_throwsBadRequest() {
        assertThrows(BadRequesException.class, () -> SensorRegistrationPayloadParser.parse("pressure:abc"));
    }

    @Test
    void parse_whenInvalidSensorId_throwsBadRequest() {
        assertThrows(BadRequesException.class, () -> SensorRegistrationPayloadParser.parse("temperature:bad id!"));
        assertThrows(BadRequesException.class, () -> SensorRegistrationPayloadParser.parse("temperature: "));
    }

    @Test
    void parse_whenSensorIdTooLong_throwsBadRequest() {
        String tooLong = "a".repeat(Identifiers.MAX_LENGTH + 1);

        assertThrows(BadRequesException.class, () -> SensorRegistrationPayloadParser.parse("temperature:" + tooLong));
    }
}
