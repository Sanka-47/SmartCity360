package com.smartcity360.zones;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Feature B: ZoneService Tree Assembly & Action Tests")
class ZoneServiceTest {

    @Mock
    private ZoneRepository repository;

    @InjectMocks
    private ZoneService zoneService;

    private ZoneEntity cityEntity;
    private ZoneEntity districtEntity;
    private ZoneEntity buildingEntity1;
    private ZoneEntity buildingEntity2;

    @BeforeEach
    void setUp() {
        cityEntity = new ZoneEntity("Capital City", ZoneType.CITY, null, 0.0);
        cityEntity.setId(1L);

        districtEntity = new ZoneEntity("Downtown District", ZoneType.DISTRICT, cityEntity, 0.0);
        districtEntity.setId(2L);

        buildingEntity1 = new ZoneEntity("Hospital A", ZoneType.BUILDING, districtEntity, 350.0);
        buildingEntity1.setId(3L);

        buildingEntity2 = new ZoneEntity("Mall B", ZoneType.BUILDING, districtEntity, 250.0);
        buildingEntity2.setId(4L);
    }

    @Test
    @DisplayName("Should assemble composite tree from database entities and calculate total usage")
    void testBuildCompositeTree() {
        when(repository.findAll()).thenReturn(List.of(cityEntity, districtEntity, buildingEntity1, buildingEntity2));

        CityComponent root = zoneService.buildFullCompositeTree();

        assertNotNull(root);
        assertEquals(ZoneType.CITY, root.getZoneType());
        assertEquals("Capital City", root.getName());
        assertEquals(600.0, root.reportUsage(), 0.001);
    }

    @Test
    @DisplayName("Should execute recursive power shutdown and update database")
    void testShutdownZonePower() {
        when(repository.findAll()).thenReturn(List.of(cityEntity, districtEntity, buildingEntity1, buildingEntity2));
        when(repository.findByParentId(2L)).thenReturn(List.of(buildingEntity1, buildingEntity2));
        when(repository.findByParentId(3L)).thenReturn(List.of());
        when(repository.findByParentId(4L)).thenReturn(List.of());

        zoneService.shutdownZonePower(2L);

        // Verify power status update called for district (2) and its children (3, 4)
        verify(repository, times(1)).updatePowerStatus(2L, false);
        verify(repository, times(1)).updatePowerStatus(3L, false);
        verify(repository, times(1)).updatePowerStatus(4L, false);
    }

    @Test
    @DisplayName("Should create new zone entity")
    void testCreateZone() {
        when(repository.findById(1L)).thenReturn(Optional.of(cityEntity));
        when(repository.save(any(ZoneEntity.class))).thenAnswer(i -> {
            ZoneEntity z = i.getArgument(0);
            z.setId(10L);
            return z;
        });

        ZoneEntity created = zoneService.createZone("New District", ZoneType.DISTRICT, 1L, 0.0);

        assertNotNull(created);
        assertEquals(10L, created.getId());
        assertEquals("New District", created.getName());
        assertEquals(cityEntity, created.getParent());
    }
}
