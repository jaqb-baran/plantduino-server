package pl.baran.service;

import pl.baran.domain.dto.SensorRegistrationDto;
import pl.baran.domain.shared.SensorType;
import pl.baran.exception.BadRequesException;
import pl.baran.validation.Identifiers;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static java.util.function.Predicate.not;

/**
 * Parses plain-text sensor registrations, one per line: SENSOR_TYPE:SENSOR_ID.
 */
public class SensorRegistrationPayloadParser {

    private static final String LINE_SEPARATOR = ":";
    private static final int PARTS_COUNT = 2;

    public static List<SensorRegistrationDto> parse(String rawPayload) {
        if (rawPayload == null || rawPayload.isBlank()) {
            return List.of();
        }
        return rawPayload.lines()
                .map(String::trim)
                .filter(not(String::isBlank))
                .map(SensorRegistrationPayloadParser::parseLine)
                .toList();
    }

    private static SensorRegistrationDto parseLine(String line) {
        return Optional.of(line)
                .map(aLine -> aLine.split(LINE_SEPARATOR))
                .map(Arrays::asList)
                .map(ArrayDeque::new)
                .filter(parts -> parts.size() == PARTS_COUNT)
                .map(SensorRegistrationPayloadParser::createRegistration)
                .orElseThrow(() -> new BadRequesException("Invalid sensor line, expected SENSOR_TYPE:SENSOR_ID: " + line));
    }

    private static SensorRegistrationDto createRegistration(ArrayDeque<String> parts) {
        String rawType = parts.removeFirst();
        String sensorId = parts.removeFirst().trim();
        if (sensorId.length() > Identifiers.MAX_LENGTH || !sensorId.matches(Identifiers.ID_PATTERN)) {
            throw new BadRequesException("Invalid sensor id: " + sensorId);
        }
        try {
            return new SensorRegistrationDto(sensorId, SensorType.fromString(rawType));
        } catch (IllegalArgumentException e) {
            throw new BadRequesException("Invalid sensor type: " + rawType);
        }
    }
}
