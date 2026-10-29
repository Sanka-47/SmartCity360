package com.smartcity360.streetlights;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Feature D: Flyweight Pattern Verification Tests")
class FlyweightPatternTest {

    private SharedStreetLightFactory factory;

    @BeforeEach
    void setUp() {
        factory = new SharedStreetLightFactory();
        factory.init();
    }

    @Test
    @DisplayName("SharedStreetLightFactory should return identical flyweight instance for duplicate requests")
    void testFlyweightInstanceIdentity() {
        SharedStreetLightProperties props1 = factory.getProperties("URBAN-LED-PRO-100");
        SharedStreetLightProperties props2 = factory.getProperties("URBAN-LED-PRO-100");
        SharedStreetLightProperties props3 = factory.getProperties("urban-led-pro-100"); // case-insensitive

        assertNotNull(props1);
        assertSame(props1, props2, "Factory must return the exact same flyweight instance in heap memory");
        assertSame(props1, props3, "Case-insensitive lookup should return the canonical shared instance");
        assertEquals("URBAN-LED-PRO-100", props1.getModelType());
        assertEquals(100, props1.getWattage());
        assertEquals("Philips Lumileds", props1.getLedManufacturer());
    }

    @Test
    @DisplayName("Multiple StreetLight objects should share identical intrinsic properties while retaining unique extrinsic state")
    void testExtrinsicIndependenceWithSharedIntrinsic() {
        SharedStreetLightProperties sharedProps = factory.getProperties("SOLAR-ECO-60");

        StreetLight light1 = new StreetLight(1L, "POLE-001", 40.7128, -74.0060, 100, "ON", sharedProps);
        StreetLight light2 = new StreetLight(2L, "POLE-002", 40.7135, -74.0065, 50, "DIMMED", sharedProps);
        StreetLight light3 = new StreetLight(3L, "POLE-003", 40.7140, -74.0070, 0, "OFF", sharedProps);

        // Verify shared flyweight reference
        assertSame(light1.getProperties(), light2.getProperties());
        assertSame(light2.getProperties(), light3.getProperties());

        // Verify distinct extrinsic state
        assertEquals("POLE-001", light1.getPoleCode());
        assertEquals("POLE-002", light2.getPoleCode());
        assertEquals(100, light1.getCurrentBrightness());
        assertEquals(50, light2.getCurrentBrightness());
        assertEquals(0, light3.getCurrentBrightness());

        // Modify extrinsic state on light1
        light1.setBrightness(0);
        assertEquals(0, light1.getCurrentBrightness());
        assertEquals("OFF", light1.getStatus());

        // light2 and light3 must remain completely unaffected
        assertEquals(50, light2.getCurrentBrightness());
        assertEquals("DIMMED", light2.getStatus());
        assertEquals(60, sharedProps.getWattage());
    }

    @Test
    @DisplayName("Mass deployment of 10,000 streetlights must all reference a single shared flyweight object")
    void testMassScaleFlyweightSharing() {
        final int COUNT = 10000;
        SharedStreetLightProperties sharedProps = factory.getProperties("HIGHWAY-LUMEN-250");

        List<StreetLight> fleet = new ArrayList<>(COUNT);
        for (int i = 0; i < COUNT; i++) {
            fleet.add(new StreetLight(
                    (long) i,
                    "POLE-" + i,
                    40.7000 + (i * 0.0001),
                    -74.0000 + (i * 0.0001),
                    (i % 2 == 0) ? 100 : 50,
                    (i % 2 == 0) ? "ON" : "DIMMED",
                    sharedProps
            ));
        }

        assertEquals(COUNT, fleet.size());

        // Verify all 10,000 lights point to the exact same memory instance
        for (StreetLight light : fleet) {
            assertSame(sharedProps, light.getProperties());
        }

        // Memory savings calculation
        SharedStreetLightFactory.MemorySavingsDto savings = factory.estimateMemorySavings(COUNT);
        assertTrue(savings.percentageSaved() > 90.0, "Flyweight pattern should save > 90% memory overhead for 10,000 items");
    }

    @Test
    @DisplayName("Real-time power consumption calculation scales intrinsic wattage by extrinsic brightness")
    void testPowerConsumptionCalculation() {
        SharedStreetLightProperties props100W = factory.getProperties("URBAN-LED-PRO-100");

        StreetLight light = new StreetLight(1L, "POLE-PWR", 40.71, -74.00, 100, "ON", props100W);
        assertEquals(100.0, light.calculatePowerConsumption(), 0.001, "100W light at 100% brightness should consume 100W");

        light.setBrightness(50);
        assertEquals(50.0, light.calculatePowerConsumption(), 0.001, "100W light at 50% brightness should consume 50W");

        light.setBrightness(25);
        assertEquals(25.0, light.calculatePowerConsumption(), 0.001, "100W light at 25% brightness should consume 25W");

        light.turnOff();
        assertEquals(0.0, light.calculatePowerConsumption(), 0.001, "Light turned OFF should consume 0W");
    }

    @Test
    @DisplayName("Factory should dynamically create and cache new hardware profiles on demand")
    void testDynamicModelRegistration() {
        int initialCount = factory.getCachedModelsCount();

        SharedStreetLightProperties dynamicModel = factory.getProperties("TUNNEL-TURBO-500");
        assertNotNull(dynamicModel);
        assertEquals("TUNNEL-TURBO-500", dynamicModel.getModelType());
        assertEquals(initialCount + 1, factory.getCachedModelsCount());

        // Requesting again returns the cached instance
        SharedStreetLightProperties reloaded = factory.getProperties("TUNNEL-TURBO-500");
        assertSame(dynamicModel, reloaded);
    }
}
