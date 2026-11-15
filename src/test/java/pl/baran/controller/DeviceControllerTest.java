package pl.baran.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.baran.domain.SensorRegistrationDto;
import pl.baran.domain.SensorType;
import pl.baran.dto.DeviceRegistrationRequest;
import pl.baran.dto.SensorRegistrationRequest;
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
        DeviceRegistrationRequest registrationRequest = new DeviceRegistrationRequest();
        registrationRequest.setDeviceId("device-1");

        deviceController.register(registrationRequest);

        verify(deviceService).registerDevice("device-1", List.of());
    }


    @Test
    void register_withSensors_delegatesToDeviceServiceWithMappedSensorRegistrations() {
        DeviceRegistrationRequest registrationRequest = new DeviceRegistrationRequest();
        registrationRequest.setDeviceId("device-1");

        SensorRegistrationRequest sensor = new SensorRegistrationRequest();
        sensor.setSensorId("moisture_plant_1");
        sensor.setSensorType("soil_moisture");

        registrationRequest.setSensors(List.of(sensor));

        deviceController.register(registrationRequest);

        verify(deviceService).registerDevice("device-1",
                List.of(new SensorRegistrationDto("moisture_plant_1", SensorType.fromString("soil_moisture"))));
    }
}