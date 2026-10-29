package com.smartcity360.complaints;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Feature C: ComplaintEntity JPA Entity
 * Represents citizen complaints and tracks their escalation through municipal authority tiers.
 */
@Entity
@Table(name = "citizen_complaint_escalations")
public class ComplaintEntity implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "citizen_name", nullable = false, length = 100)
    private String citizenName;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "severity_level", nullable = false, length = 20)
    private String severityLevel; // Low, Medium, High, Critical

    @Column(name = "status", nullable = false, length = 30)
    private String status; // SUBMITTED, IN_PROGRESS, RESOLVED, ESCALATED

    @Column(name = "current_handler", nullable = false, length = 50)
    private String currentHandler; // Local Staff, Supervisor, City Manager

    @Column(name = "resolution_notes", columnDefinition = "TEXT")
    private String resolutionNotes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.status == null) {
            this.status = "SUBMITTED";
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public ComplaintEntity() {
    }

    public ComplaintEntity(String citizenName, String description, String severityLevel, String status, String currentHandler) {
        this.citizenName = citizenName;
        this.description = description;
        this.severityLevel = severityLevel;
        this.status = status;
        this.currentHandler = currentHandler;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCitizenName() {
        return citizenName;
    }

    public void setCitizenName(String citizenName) {
        this.citizenName = citizenName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getSeverityLevel() {
        return severityLevel;
    }

    public void setSeverityLevel(String severityLevel) {
        this.severityLevel = severityLevel;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCurrentHandler() {
        return currentHandler;
    }

    public void setCurrentHandler(String currentHandler) {
        this.currentHandler = currentHandler;
    }

    public String getResolutionNotes() {
        return resolutionNotes;
    }

    public void setResolutionNotes(String resolutionNotes) {
        this.resolutionNotes = resolutionNotes;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    @Override
    public String toString() {
        return "ComplaintEntity{" +
                "id=" + id +
                ", citizenName='" + citizenName + '\'' +
                ", severityLevel='" + severityLevel + '\'' +
                ", status='" + status + '\'' +
                ", currentHandler='" + currentHandler + '\'' +
                '}';
    }
}
