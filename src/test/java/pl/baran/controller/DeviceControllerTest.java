package pl.baran.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.baran.domain.dto.SensorRegistrationDto;
import pl.baran.domain.shared.SensorType;
import pl.baran.controller.dto.req.DeviceRegistrationRequest;
import pl.baran.controller.dto.req.SensorRegistrationRequest;
import pl.baran.service.DeviceService;

import java.util.List;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class DeviceControllerTest {


    @Mock
    DeviceService deviceService;

    DeviceController deviceController;

    @BeforeEach
    void setUp() {
        deviceController = new DeviceController(deviceService);
    }

    @Test
    void register_withNoSensors_delegatesToDeviceServiceWithEmptySensorList(){
        DeviceRegistrationRequest registrationRequest = new DeviceRegistrationRequest("device-1", null);

        deviceController.register(registrationRequest);

        verify(deviceService).registerDevice("device-1", List.of());
    }


    @Test
    void register_withSensors_delegatesToDeviceServiceWithMappedSensorRegistrations() {
        DeviceRegistrationRequest registrationRequest = new DeviceRegistrationRequest("device-1",
                List.of(new SensorRegistrationRequest("moisture_plant_1", "soil_moisture")));

        deviceController.register(registrationRequest);

        verify(deviceService).registerDevice("device-1",
                List.of(new SensorRegistrationDto("moisture_plant_1", SensorType.fromString("soil_moisture"))));
    }

    @Test
    void registerFromText_parsesLinesAndDelegatesToDeviceService() {
        deviceController.registerFromText("device-1", "SOIL_MOISTURE:fikus\nsoil_moisture:sterlicja\n");

        verify(deviceService).registerDevice("device-1", List.of(
                new SensorRegistrationDto("fikus", SensorType.SOIL_MOISTURE),
                new SensorRegistrationDto("sterlicja", SensorType.SOIL_MOISTURE)));
    }
}
