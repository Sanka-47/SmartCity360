package com.smartcity360.streetlights;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Feature D: StreetLightService Mockito Unit Tests")
class StreetLightServiceTest {

    @Mock
    private StreetLightRepository repository;

    @Spy
    private SharedStreetLightFactory factory = new SharedStreetLightFactory();

    @InjectMocks
    private StreetLightService streetLightService;

    @BeforeEach
    void setUp() {
        factory.init();
    }

    @Test
    @DisplayName("simulateMassDeployment should instantiate specified count referencing a single flyweight")
    void testSimulateMassDeployment() {
        final int COUNT = 5000;
        StreetLightService.SimulationSummary summary = streetLightService.simulateMassDeployment(COUNT, "URBAN-LED-PRO-100");

        assertNotNull(summary);
        assertEquals(COUNT, summary.simulatedLightsCount());
        assertEquals("URBAN-LED-PRO-100", summary.modelType());
        assertEquals(100, summary.unitWattage());
        assertEquals(COUNT, summary.sharedReferenceCount());
        assertEquals(1, summary.distinctIntrinsicInstances());
        assertTrue(summary.totalPowerWatts() > 0);
        assertTrue(summary.totalPowerKilowatts() > 0);
        assertTrue(summary.memorySavingsPercentage() > 80.0);
    }

    @Test
    @DisplayName("getAllStreetLights should map DB entities to flyweight client models")
    void testGetAllStreetLights() {
        StreetLightEntity entity1 = new StreetLightEntity("POLE-1", 40.71, -74.00, 100, "ON", "URBAN-LED-PRO-100");
        entity1.setId(1L);
        StreetLightEntity entity2 = new StreetLightEntity("POLE-2", 40.72, -74.01, 50, "DIMMED", "SOLAR-ECO-60");
        entity2.setId(2L);

        when(repository.findAll()).thenReturn(List.of(entity1, entity2));

        List<StreetLight> result = streetLightService.getAllStreetLights();

        assertNotNull(result);
        assertEquals(2, result.size());

        StreetLight light1 = result.get(0);
        assertEquals("POLE-1", light1.getPoleCode());
        assertEquals(100, light1.getCurrentBrightness());
        assertEquals("URBAN-LED-PRO-100", light1.getProperties().getModelType());
        assertEquals(100.0, light1.calculatePowerConsumption());

        StreetLight light2 = result.get(1);
        assertEquals("POLE-2", light2.getPoleCode());
        assertEquals(50, light2.getCurrentBrightness());
        assertEquals("SOLAR-ECO-60", light2.getProperties().getModelType());
        assertEquals(30.0, light2.calculatePowerConsumption()); // 60W * 50% = 30W
    }

    @Test
    @DisplayName("getStreetLightById should return model with attached flyweight if found")
    void testGetStreetLightById() {
        StreetLightEntity entity = new StreetLightEntity("POLE-HIGHWAY-01", 40.75, -73.98, 80, "ON", "HIGHWAY-LUMEN-250");
        entity.setId(10L);

        when(repository.findById(10L)).thenReturn(Optional.of(entity));

        Optional<StreetLight> result = streetLightService.getStreetLightById(10L);

        assertTrue(result.isPresent());
        StreetLight light = result.get();
        assertEquals(10L, light.getId());
        assertEquals("POLE-HIGHWAY-01", light.getPoleCode());
        assertEquals("HIGHWAY-LUMEN-250", light.getProperties().getModelType());
        assertEquals(250, light.getProperties().getWattage());
        assertEquals(200.0, light.calculatePowerConsumption()); // 250W * 80% = 200W
    }

    @Test
    @DisplayName("deployStreetLight should persist entity and return client model")
    void testDeployStreetLight() {
        StreetLightEntity savedEntity = new StreetLightEntity("POLE-NEW-99", 40.73, -74.02, 100, "ON", "PARK-AMBIENT-40");
        savedEntity.setId(99L);

        when(repository.save(any(StreetLightEntity.class))).thenReturn(savedEntity);

        StreetLight deployed = streetLightService.deployStreetLight(
                "POLE-NEW-99", 40.73, -74.02, 100, "ON", "PARK-AMBIENT-40"
        );

        assertNotNull(deployed);
        assertEquals(99L, deployed.getId());
        assertEquals("POLE-NEW-99", deployed.getPoleCode());
        assertEquals("PARK-AMBIENT-40", deployed.getProperties().getModelType());
        assertEquals(40, deployed.getProperties().getWattage());

        verify(repository, times(1)).save(any(StreetLightEntity.class));
    }

    @Test
    @DisplayName("updateBrightness should update repository and clamp brightness to 0-100")
    void testUpdateBrightness() {
        streetLightService.updateBrightness(5L, 75);
        verify(repository, times(1)).updateBrightnessAndStatus(5L, 75, "DIMMED");

        streetLightService.updateBrightness(6L, 0);
        verify(repository, times(1)).updateBrightnessAndStatus(6L, 0, "OFF");

        streetLightService.updateBrightness(7L, 100);
        verify(repository, times(1)).updateBrightnessAndStatus(7L, 100, "ON");

        streetLightService.updateBrightness(8L, 150); // should clamp to 100
        verify(repository, times(1)).updateBrightnessAndStatus(8L, 100, "ON");
    }
}
