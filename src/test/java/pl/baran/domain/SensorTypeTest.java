package pl.baran.domain;

import org.junit.jupiter.api.Test;
import pl.baran.domain.shared.SensorType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SensorTypeTest {

    @Test
    void fromString_whenKnownValue_returnsMatchingType() {
        assertEquals(SensorType.TEMPERATURE, SensorType.fromString("temperature"));
        assertEquals(SensorType.SOIL_MOISTURE, SensorType.fromString(" soil_moisture "));
    }

    @Test
    void fromString_whenValueIsNotSupported_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> SensorType.fromString("light"));
    }
}
