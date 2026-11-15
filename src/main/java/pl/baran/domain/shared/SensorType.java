package pl.baran.domain.shared;

import java.util.Locale;

import static java.util.Optional.ofNullable;

public enum SensorType {
    TEMPERATURE,
    HUMIDITY,
    SOIL_MOISTURE;

    public static SensorType fromString(String value) {
        return ofNullable(value)
                .map(type -> valueOf(type.trim().toUpperCase(Locale.ROOT)))
                .orElseThrow(() -> new IllegalArgumentException("Invalid sensor type: " + value));
    }
}
