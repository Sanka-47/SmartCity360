package com.smartcity360.energy;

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
@DisplayName("Feature A: EnergyService Unit Tests")
class EnergyServiceTest {

    @Mock
    private EnergyReadingRepository repository;

    @InjectMocks
    private EnergyService energyService;

    @Test
    @DisplayName("Should ingest telemetry and persist EnergyReading through decorator pipeline")
    void testIngestTelemetrySuccess() {
        when(repository.save(any(EnergyReading.class))).thenAnswer(invocation -> {
            EnergyReading r = invocation.getArgument(0);
            r.setId(101L);
            return r;
        });

        String raw = "kwh=412.5;voltage=230.2;current=18.5";
        EnergyReading result = energyService.ingestTelemetry(
                "MTR-TEST-100",
                raw,
                true,
                AuthenticationDecorator.DEFAULT_AUTH_TOKEN,
                true,
                true
        );

        assertNotNull(result);
        assertEquals(101L, result.getId());
        assertEquals("MTR-TEST-100", result.getMeterId());
        assertEquals(raw, result.getRawPayload());
        assertNotNull(result.getProcessedPayload());
        assertNotEquals(raw, result.getProcessedPayload());
        assertTrue(result.getProcessedPayload().startsWith("ENC:"));

        verify(repository, times(1)).save(any(EnergyReading.class));
    }

    @Test
    @DisplayName("Should fail ingestion when authentication token is invalid")
    void testIngestTelemetryAuthFailure() {
        assertThrows(SecurityException.class, () ->
                energyService.ingestTelemetry(
                        "MTR-TEST-100",
                        "kwh=100",
                        true,
                        "INVALID_TOKEN_ABC",
                        false,
                        false
                )
        );

        verify(repository, never()).save(any(EnergyReading.class));
    }

    @Test
    @DisplayName("Should retrieve reading by ID and list all readings")
    void testRepositoryDelegations() {
        EnergyReading r = new EnergyReading("MTR-1", "raw", "proc", null);
        r.setId(1L);

        when(repository.findById(1L)).thenReturn(Optional.of(r));
        when(repository.findAll()).thenReturn(List.of(r));

        Optional<EnergyReading> found = energyService.getReadingById(1L);
        assertTrue(found.isPresent());
        assertEquals("MTR-1", found.get().getMeterId());

        List<EnergyReading> all = energyService.getAllReadings();
        assertEquals(1, all.size());
    }
}
