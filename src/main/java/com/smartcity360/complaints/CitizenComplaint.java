package com.smartcity360.complaints;

import com.smartcity360.common.BaseEntity;
import com.smartcity360.zones.SmartZone;
import jakarta.persistence.*;

/**
 * Feature C: Citizen Complaint Entity representing municipal grievance tickets.
 */
@Entity
@Table(name = "complaints")
public class CitizenComplaint extends BaseEntity {

    @Column(name = "ticket_number", nullable = false, unique = true, length = 36)
    private String ticketNumber;

    @Column(name = "citizen_name", nullable = false, length = 100)
    private String citizenName;

    @Column(name = "citizen_email", nullable = false, length = 100)
    private String citizenEmail;

    @Column(name = "category", nullable = false, length = 50)
    private String category;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    private ComplaintPriority priority = ComplaintPriority.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ComplaintStatus status = ComplaintStatus.SUBMITTED;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "zone_id")
    private SmartZone zone;

    @Column(name = "assigned_officer", length = 100)
    private String assignedOfficer;

    @Column(name = "resolution_notes", columnDefinition = "TEXT")
    private String resolutionNotes;

    public CitizenComplaint() {
    }

    public CitizenComplaint(String ticketNumber, String citizenName, String citizenEmail,
                            String category, String title, String description,
                            ComplaintPriority priority, SmartZone zone) {
        this.ticketNumber = ticketNumber;
        this.citizenName = citizenName;
        this.citizenEmail = citizenEmail;
        this.category = category;
        this.title = title;
        this.description = description;
        this.priority = priority != null ? priority : ComplaintPriority.MEDIUM;
        this.status = ComplaintStatus.SUBMITTED;
        this.zone = zone;
    }

    public String getTicketNumber() {
        return ticketNumber;
    }

    public void setTicketNumber(String ticketNumber) {
        this.ticketNumber = ticketNumber;
    }

    public String getCitizenName() {
        return citizenName;
    }

    public void setCitizenName(String citizenName) {
        this.citizenName = citizenName;
    }

    public String getCitizenEmail() {
        return citizenEmail;
    }

    public void setCitizenEmail(String citizenEmail) {
        this.citizenEmail = citizenEmail;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ComplaintPriority getPriority() {
        return priority;
    }

    public void setPriority(ComplaintPriority priority) {
        this.priority = priority;
    }

    public ComplaintStatus getStatus() {
        return status;
    }

    public void setStatus(ComplaintStatus status) {
        this.status = status;
    }

    public SmartZone getZone() {
        return zone;
    }

    public void setZone(SmartZone zone) {
        this.zone = zone;
    }

    public String getAssignedOfficer() {
        return assignedOfficer;
    }

    public void setAssignedOfficer(String assignedOfficer) {
        this.assignedOfficer = assignedOfficer;
    }

    public String getResolutionNotes() {
        return resolutionNotes;
    }

    public void setResolutionNotes(String resolutionNotes) {
        this.resolutionNotes = resolutionNotes;
    }
}
