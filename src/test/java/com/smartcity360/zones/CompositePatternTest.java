package com.smartcity360.zones;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Feature B: Composite Pattern Hierarchy Tests")
class CompositePatternTest {

    @Test
    @DisplayName("Building leaf node should report usage when power is active and 0 when shut down")
    void testBuildingLeaf() {
        Building b = new Building(1L, "City Hall", 250.0);

        assertTrue(b.isPowerActive());
        assertEquals(250.0, b.reportUsage());
        assertEquals(ZoneType.BUILDING, b.getZoneType());

        // Shut down power
        b.shutdownPower();
        assertFalse(b.isPowerActive());
        assertEquals(0.0, b.reportUsage());
    }

    @Test
    @DisplayName("CompositeZone should add/remove components and report aggregated child usage")
    void testCompositeAggregation() {
        CompositeZone street = new CompositeZone(10L, "Main Street", ZoneType.STREET);
        Building b1 = new Building(1L, "Library", 120.0);
        Building b2 = new Building(2L, "Post Office", 80.0);

        street.add(b1);
        street.add(b2);

        assertEquals(2, street.getChildren().size());
        assertEquals(200.0, street.reportUsage(), 0.001);

        street.remove(b2);
        assertEquals(1, street.getChildren().size());
        assertEquals(120.0, street.reportUsage(), 0.001);
    }

    @Test
    @DisplayName("Multi-Tier Composite Hierarchy: City -> District -> Street -> Building")
    void testFullHierarchyRecursiveOperations() {
        // Build 4-tier tree:
        // City
        //   └── District A
        //         └── Street 1
        //               ├── Tower A (300 kWh)
        //               └── Tower B (200 kWh)
        //   └── District B
        //         └── Street 2
        //               └── Factory (500 kWh)

        CompositeZone city = new CompositeZone(1L, "Metro City", ZoneType.CITY);
        CompositeZone districtA = new CompositeZone(2L, "District A", ZoneType.DISTRICT);
        CompositeZone districtB = new CompositeZone(3L, "District B", ZoneType.DISTRICT);
        CompositeZone street1 = new CompositeZone(4L, "Street 1", ZoneType.STREET);
        CompositeZone street2 = new CompositeZone(5L, "Street 2", ZoneType.STREET);

        Building towerA = new Building(6L, "Tower A", 300.0);
        Building towerB = new Building(7L, "Tower B", 200.0);
        Building factory = new Building(8L, "Factory", 500.0);

        street1.add(towerA);
        street1.add(towerB);
        districtA.add(street1);

        street2.add(factory);
        districtB.add(street2);

        city.add(districtA);
        city.add(districtB);

        // Verify recursive aggregated usage: 300 + 200 + 500 = 1000 kWh
        assertEquals(1000.0, city.reportUsage(), 0.001);
        assertEquals(500.0, districtA.reportUsage(), 0.001);
        assertEquals(500.0, districtB.reportUsage(), 0.001);

        // Execute displayDetails (should execute without error across the tree)
        assertDoesNotThrow(city::displayDetails);

        // Emergency shutdown on District A only
        districtA.shutdownPower();

        assertFalse(districtA.isPowerActive());
        assertFalse(street1.isPowerActive());
        assertFalse(towerA.isPowerActive());
        assertFalse(towerB.isPowerActive());

        // District B and City overall should reflect that District A is off
        assertTrue(districtB.isPowerActive());
        assertTrue(factory.isPowerActive());

        assertEquals(0.0, districtA.reportUsage(), 0.001);
        assertEquals(500.0, districtB.reportUsage(), 0.001);
        assertEquals(500.0, city.reportUsage(), 0.001);

        // Emergency shutdown on entire City
        city.shutdownPower();
        assertFalse(city.isPowerActive());
        assertFalse(districtB.isPowerActive());
        assertFalse(factory.isPowerActive());
        assertEquals(0.0, city.reportUsage(), 0.001);
    }
}
