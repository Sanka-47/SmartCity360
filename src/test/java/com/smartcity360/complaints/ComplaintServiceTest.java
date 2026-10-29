package com.smartcity360.complaints;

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
@DisplayName("Feature C: ComplaintService Tests")
class ComplaintServiceTest {

    @Mock
    private ComplaintRepository repository;

    @InjectMocks
    private ComplaintService complaintService;

    @BeforeEach
    void setUp() {
        complaintService.initChain();
    }

    @Test
    @DisplayName("Should process Low severity complaint through chain and persist entity")
    void testProcessLowComplaint() {
        when(repository.save(any(ComplaintEntity.class))).thenAnswer(invocation -> {
            ComplaintEntity e = invocation.getArgument(0);
            e.setId(10L);
            return e;
        });

        ComplaintEntity saved = complaintService.processComplaint("Sarah", "Pothole on 2nd Ave", "Low");

        assertNotNull(saved);
        assertEquals(10L, saved.getId());
        assertEquals("Sarah", saved.getCitizenName());
        assertEquals("Low", saved.getSeverityLevel());
        assertEquals("RESOLVED", saved.getStatus());
        assertEquals("Local Staff", saved.getCurrentHandler());

        verify(repository, times(1)).save(any(ComplaintEntity.class));
    }

    @Test
    @DisplayName("Should process Critical severity complaint and persist as ESCALATED under City Manager")
    void testProcessCriticalComplaint() {
        when(repository.save(any(ComplaintEntity.class))).thenAnswer(invocation -> {
            ComplaintEntity e = invocation.getArgument(0);
            e.setId(20L);
            return e;
        });

        ComplaintEntity saved = complaintService.processComplaint("Mayor's Office", "Dam failure warning", "Critical");

        assertNotNull(saved);
        assertEquals(20L, saved.getId());
        assertEquals("Critical", saved.getSeverityLevel());
        assertEquals("ESCALATED", saved.getStatus());
        assertEquals("City Manager", saved.getCurrentHandler());

        verify(repository, times(1)).save(any(ComplaintEntity.class));
    }

    @Test
    @DisplayName("Should reject blank citizen name or description")
    void testValidationFailure() {
        assertThrows(IllegalArgumentException.class, () ->
                complaintService.processComplaint("", "Description", "Low"));
        assertThrows(IllegalArgumentException.class, () ->
                complaintService.processComplaint("Citizen", "  ", "Low"));
    }

    @Test
    @DisplayName("Should delegate query methods to repository")
    void testRepositoryDelegation() {
        ComplaintEntity sample = new ComplaintEntity("Citizen", "Issue", "Medium", "RESOLVED", "Supervisor");
        sample.setId(1L);

        when(repository.findAll()).thenReturn(List.of(sample));
        when(repository.findById(1L)).thenReturn(Optional.of(sample));

        assertEquals(1, complaintService.getAllComplaints().size());
        assertTrue(complaintService.getComplaintById(1L).isPresent());
    }
}
