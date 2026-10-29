package com.smartcity360;

import com.smartcity360.complaints.CitizenComplaintRepository;
import com.smartcity360.complaints.ComplaintPriority;
import com.smartcity360.complaints.ComplaintStatus;
import com.smartcity360.complaints.CitizenComplaint;
import com.smartcity360.reporting.ReportSummaryDto;
import com.smartcity360.reporting.ReportingService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Architecture & Service Mockito Tests")
class SmartCity360ArchitectureTest {

    @Mock
    private EntityManager entityManager;

    @Mock
    private TypedQuery<Long> countQuery;

    @InjectMocks
    private ReportingService reportingService;

    @Test
    @DisplayName("ReportingService should aggregate stats using JPA EntityManager mocks")
    void testReportingServiceSummary() {
        when(entityManager.createQuery(anyString(), eq(Long.class))).thenReturn(countQuery);
        when(countQuery.setParameter(anyString(), any())).thenReturn(countQuery);
        when(countQuery.getSingleResult())
                .thenReturn(3L)   // totalZones
                .thenReturn(15L)  // totalComplaints
                .thenReturn(4L)   // pendingComplaints
                .thenReturn(120L); // totalStreetlights

        ReportSummaryDto summary = reportingService.generateCityWideSummary();

        assertNotNull(summary);
        assertEquals(3L, summary.totalZones());
        assertEquals(15L, summary.totalComplaints());
        assertEquals(4L, summary.pendingComplaints());
        assertEquals(120L, summary.totalStreetlights());
        assertNotNull(summary.generatedAt());
    }

    @Test
    @DisplayName("Complaint repository mock should retrieve complaint by ticket")
    void testComplaintRepositoryMock() {
        CitizenComplaintRepository mockRepo = mock(CitizenComplaintRepository.class);
        CitizenComplaint complaint = new CitizenComplaint(
                "CMP-TEST-001",
                "Alice Citizen",
                "alice@city.gov",
                "WATER_LEAK",
                "Leaking main pipe",
                "Water leaking on 5th avenue",
                ComplaintPriority.HIGH,
                null
        );

        when(mockRepo.findByTicketNumber("CMP-TEST-001")).thenReturn(Optional.of(complaint));

        Optional<CitizenComplaint> result = mockRepo.findByTicketNumber("CMP-TEST-001");
        assertTrue(result.isPresent());
        assertEquals("Alice Citizen", result.get().getCitizenName());
        assertEquals(ComplaintStatus.SUBMITTED, result.get().getStatus());
    }
}
