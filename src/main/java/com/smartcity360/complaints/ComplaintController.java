package com.smartcity360.complaints;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.List;

/**
 * Controller Layer: JSF Managed Bean for Feature C (Complaint Escalations).
 * Handles citizen grievance submissions from web forms and displays routing and
 * escalation results across municipal authority tiers.
 */
@Named("complaintController")
@RequestScoped
public class ComplaintController implements Serializable {

    @Inject
    private ComplaintService complaintService;

    // Web form inputs
    private String citizenName;
    private String description;
    private String severityLevel = "Low";

    // Results feedback
    private String statusMessage;
    private String errorMessage;
    private ComplaintEntity lastComplaint;

    @PostConstruct
    public void init() {
        this.citizenName = "Marcus Aurelius";
        this.description = "Streetlight pole flickering in residential square.";
        this.severityLevel = "Medium";
    }

    /**
     * Action method called upon web form submission.
     */
    public void submitComplaint() {
        this.statusMessage = null;
        this.errorMessage = null;

        try {
            if (citizenName == null || citizenName.trim().isEmpty()) {
                throw new IllegalArgumentException("Citizen name is required.");
            }
            if (description == null || description.trim().isEmpty()) {
                throw new IllegalArgumentException("Description of the complaint is required.");
            }

            this.lastComplaint = complaintService.processComplaint(
                    citizenName.trim(),
                    description.trim(),
                    severityLevel
            );

            this.statusMessage = String.format("Complaint #%d submitted successfully! Routed to [%s] with status: %s",
                    lastComplaint.getId(), lastComplaint.getCurrentHandler(), lastComplaint.getStatus());

            addFacesMessage(FacesMessage.SEVERITY_INFO, "Complaint Processed", statusMessage);

            // Clear description for next submission
            this.description = "";

        } catch (Exception ex) {
            this.errorMessage = "Submission Failed: " + ex.getMessage();
            addFacesMessage(FacesMessage.SEVERITY_ERROR, "Error", errorMessage);
        }
    }

    /**
     * Resets form fields.
     */
    public void clearForm() {
        this.citizenName = "";
        this.description = "";
        this.severityLevel = "Low";
        this.statusMessage = null;
        this.errorMessage = null;
        this.lastComplaint = null;
    }

    /**
     * Loads sample complaint for testing different tiers of the Chain of Responsibility.
     */
    public void loadSample(String level) {
        this.severityLevel = level;
        switch (level) {
            case "Low" -> {
                this.citizenName = "Jane Miller";
                this.description = "Leaves accumulated in the public park pathway.";
            }
            case "Medium" -> {
                this.citizenName = "David Baker";
                this.description = "Water pressure drop reported across building units.";
            }
            case "High" -> {
                this.citizenName = "Chief Inspector Lee";
                this.description = "Traffic signal outage at major highway junction.";
            }
            case "Critical" -> {
                this.citizenName = "Grid Operator Vance";
                this.description = "Substation transformer explosion with active fire hazard!";
            }
            default -> {
                this.citizenName = "Citizen";
                this.description = "General municipal feedback.";
            }
        }
        this.statusMessage = "Loaded sample " + level + "-severity scenario.";
    }

    public List<ComplaintEntity> getComplaints() {
        return complaintService.getAllComplaints();
    }

    public long getTotalCount() {
        return complaintService.getCount();
    }

    public String[] getAvailableSeverities() {
        return new String[]{"Low", "Medium", "High", "Critical"};
    }

    private void addFacesMessage(FacesMessage.Severity severity, String summary, String detail) {
        FacesContext context = FacesContext.getCurrentInstance();
        if (context != null) {
            context.addMessage(null, new FacesMessage(severity, summary, detail));
        }
    }

    // Getters and Setters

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

    public String getStatusMessage() {
        return statusMessage;
    }

    public void setStatusMessage(String statusMessage) {
        this.statusMessage = statusMessage;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public ComplaintEntity getLastComplaint() {
        return lastComplaint;
    }

    public void setLastComplaint(ComplaintEntity lastComplaint) {
        this.lastComplaint = lastComplaint;
    }
}
