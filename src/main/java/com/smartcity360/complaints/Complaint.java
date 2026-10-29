package com.smartcity360.complaints;

import java.io.Serializable;

/**
 * Domain model object representing a citizen complaint request in the
 * Chain of Responsibility pattern.
 */
public class Complaint implements Serializable {

    private Long id;
    private String citizenName;
    private String description;
    private String severityLevel; // Low, Medium, High, Critical
    private String status = "SUBMITTED";
    private String currentHandler = "Pending";
    private String resolutionNotes;

    public Complaint() {
    }

    public Complaint(String citizenName, String description, String severityLevel) {
        this.citizenName = citizenName;
        this.description = description;
        this.severityLevel = severityLevel;
        this.status = "SUBMITTED";
        this.currentHandler = "Pending";
    }

    public Complaint(Long id, String citizenName, String description, String severityLevel, String status, String currentHandler) {
        this.id = id;
        this.citizenName = citizenName;
        this.description = description;
        this.severityLevel = severityLevel;
        this.status = status;
        this.currentHandler = currentHandler;
    }

    public void markResolved(String handlerName, String notes) {
        this.status = "RESOLVED";
        this.currentHandler = handlerName;
        this.resolutionNotes = notes;
    }

    public void markInProgress(String handlerName, String notes) {
        this.status = "IN_PROGRESS";
        this.currentHandler = handlerName;
        this.resolutionNotes = notes;
    }

    public void markEscalated(String handlerName, String notes) {
        this.status = "ESCALATED";
        this.currentHandler = handlerName;
        this.resolutionNotes = notes;
    }

    // Getters and Setters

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

    @Override
    public String toString() {
        return "Complaint{" +
                "id=" + id +
                ", citizenName='" + citizenName + '\'' +
                ", severityLevel='" + severityLevel + '\'' +
                ", status='" + status + '\'' +
                ", currentHandler='" + currentHandler + '\'' +
                ", notes='" + resolutionNotes + '\'' +
                '}';
    }
}
