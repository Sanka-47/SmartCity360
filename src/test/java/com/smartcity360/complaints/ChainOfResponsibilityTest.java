package com.smartcity360.complaints;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Feature C: Chain of Responsibility Escalation Tests")
class ChainOfResponsibilityTest {

    private ComplaintHandler chainRoot;
    private LocalStaffHandler localStaff;
    private SupervisorHandler supervisor;
    private CityManagerHandler cityManager;

    @BeforeEach
    void setUp() {
        localStaff = new LocalStaffHandler();
        supervisor = new SupervisorHandler();
        cityManager = new CityManagerHandler();

        localStaff.setNextHandler(supervisor);
        supervisor.setNextHandler(cityManager);

        chainRoot = localStaff;
    }

    @Test
    @DisplayName("Low severity complaint should be resolved directly by LocalStaffHandler")
    void testLowSeverityHandledByLocalStaff() {
        Complaint complaint = new Complaint("Alice", "Trash can full in park", "Low");
        chainRoot.handleComplaint(complaint);

        assertEquals("RESOLVED", complaint.getStatus());
        assertEquals("Local Staff", complaint.getCurrentHandler());
        assertNotNull(complaint.getResolutionNotes());
        assertTrue(complaint.getResolutionNotes().contains("Local Staff"));
    }

    @Test
    @DisplayName("Medium severity complaint should be escalated to and resolved by SupervisorHandler")
    void testMediumSeverityHandledBySupervisor() {
        Complaint complaint = new Complaint("Bob", "Traffic light timing misaligned", "Medium");
        chainRoot.handleComplaint(complaint);

        assertEquals("RESOLVED", complaint.getStatus());
        assertEquals("Supervisor", complaint.getCurrentHandler());
        assertNotNull(complaint.getResolutionNotes());
        assertTrue(complaint.getResolutionNotes().contains("Supervisor"));
    }

    @Test
    @DisplayName("High severity complaint should reach CityManagerHandler with IN_PROGRESS status")
    void testHighSeverityHandledByCityManager() {
        Complaint complaint = new Complaint("Charlie", "Water main break causing roadway collapse", "High");
        chainRoot.handleComplaint(complaint);

        assertEquals("IN_PROGRESS", complaint.getStatus());
        assertEquals("City Manager", complaint.getCurrentHandler());
        assertNotNull(complaint.getResolutionNotes());
        assertTrue(complaint.getResolutionNotes().contains("City Manager"));
    }

    @Test
    @DisplayName("Critical severity complaint should be ESCALATED by CityManagerHandler")
    void testCriticalSeverityEscalatedByCityManager() {
        Complaint complaint = new Complaint("Dave", "Toxic chemical leak near school district!", "Critical");
        chainRoot.handleComplaint(complaint);

        assertEquals("ESCALATED", complaint.getStatus());
        assertEquals("City Manager", complaint.getCurrentHandler());
        assertNotNull(complaint.getResolutionNotes());
        assertTrue(complaint.getResolutionNotes().contains("CRITICAL ESCALATION"));
    }

    @Test
    @DisplayName("Handler without nextHandler should flag unhandled complaints")
    void testEndOfTheChainWithoutHandler() {
        LocalStaffHandler standaloneStaff = new LocalStaffHandler();
        Complaint highComplaint = new Complaint("Eve", "Major power outage", "High");

        standaloneStaff.handleComplaint(highComplaint);
        assertEquals("UNHANDLED", highComplaint.getStatus());
    }
}
