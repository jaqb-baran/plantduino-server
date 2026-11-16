package pl.baran.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pl.baran.domain.dto.ToBeSavedTelemetryReadingDto;
import pl.baran.domain.shared.SensorType;
import pl.baran.exception.BadRequesException;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static java.util.Optional.empty;
import static java.util.Optional.ofNullable;
import static java.util.function.Predicate.not;

public class TelemetryPayloadParser {

    private static final Logger log = LoggerFactory.getLogger(TelemetryPayloadParser.class);

    public static List<ToBeSavedTelemetryReadingDto> parse(String rawPayload) {
        List<ToBeSavedTelemetryReadingDto> readings = ofNullable(rawPayload)
                .filter(not(String::isBlank))
                .map(String::lines)
                .map(TelemetryPayloadParser::parseLines)
                .orElseThrow(() -> new BadRequesException("Telemetry payload must not be blank"));

        if(readings.isEmpty()) {
            log.warn("No valid sensor readings could be parsed from the telemetry payload");
        }


        return readings;
    }

    private static List<ToBeSavedTelemetryReadingDto> parseLines(Stream<String> line) {
        return line.map(String::trim)
                .filter(not(String::isBlank))
                .map(TelemetryPayloadParser::parseLine)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .toList();
    }

    private static Optional<ToBeSavedTelemetryReadingDto> parseLine(String parsedLine) {
        return ofNullable(parsedLine).map(line -> line.split(":"))
                .map(Arrays::asList)
                .map(ArrayDeque::new)
                .flatMap(TelemetryPayloadParser::createSensorReading);
    }

    private static Optional<ToBeSavedTelemetryReadingDto> createSensorReading(ArrayDeque<String> sensorTelemetry) {
        var sensorType = ofNullable(sensorTelemetry.poll());
        var sensorId = ofNullable(sensorTelemetry.poll());
        var sensorValue = ofNullable(sensorTelemetry.poll());

        if(sensorId.isEmpty() || sensorValue.isEmpty() || sensorType.isEmpty()) {
            log.warn("Invalid telemetry line, expected SENSOR_TYPE:SENSOR_KEY:VALUE");
            return empty();
        }

        return parseValues(sensorId.get(), sensorValue.get(), sensorType.get());
    }

    private static Optional<ToBeSavedTelemetryReadingDto> parseValues(String sensorId, String rawValue, String sensorType) {
        try{
            double value = Double.parseDouble(rawValue);
            SensorType type = SensorType.fromString(sensorType);
            return Optional.of(new ToBeSavedTelemetryReadingDto(type, sensorId, value));
        } catch (NumberFormatException e) {
            log.warn("Invalid sensor value: {}", rawValue);
            return empty();
        } catch (IllegalArgumentException e) {
            log.warn("Invalid sensor type: {}", sensorType);
            return empty();
        }
    }
}
