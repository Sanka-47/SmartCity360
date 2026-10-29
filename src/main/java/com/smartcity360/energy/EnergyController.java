package com.smartcity360.energy;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.List;

/**
 * Controller Layer: JSF Managed Bean for Feature A.
 * Handles web form inputs for testing energy telemetry ingestion and viewing saved readings.
 */
@Named("energyController")
@RequestScoped
public class EnergyController implements Serializable {

    @Inject
    private EnergyService energyService;

    // Web form input model
    private String meterId;
    private String rawPayload;
    private String authToken;
    private boolean enableAuthentication = true;
    private boolean enableCompression = true;
    private boolean enableEncryption = true;

    // Feedback and results
    private String statusMessage;
    private String errorMessage;
    private EnergyReading lastReading;

    @PostConstruct
    public void init() {
        this.meterId = "MTR-CENTRAL-0101";
        this.rawPayload = "kwh=184.65;voltage=230.4;current=14.2A;powerFactor=0.97;freq=50Hz";
        this.authToken = AuthenticationDecorator.DEFAULT_AUTH_TOKEN;
    }

    /**
     * Action method triggered when the user submits telemetry from the JSF web form.
     */
    public void submitTelemetry() {
        this.statusMessage = null;
        this.errorMessage = null;

        try {
            if (meterId == null || meterId.trim().isEmpty()) {
                throw new IllegalArgumentException("Meter ID is required.");
            }
            if (rawPayload == null || rawPayload.trim().isEmpty()) {
                throw new IllegalArgumentException("Raw telemetry payload is required.");
            }

            this.lastReading = energyService.ingestTelemetry(
                    meterId.trim(),
                    rawPayload.trim(),
                    enableAuthentication,
                    authToken,
                    enableCompression,
                    enableEncryption
            );

            this.statusMessage = String.format("Telemetry ingested successfully! Reading ID: #%d (Meter: %s)",
                    lastReading.getId(), lastReading.getMeterId());

            addFacesMessage(FacesMessage.SEVERITY_INFO, "Success", statusMessage);

        } catch (SecurityException se) {
            this.errorMessage = "Security Validation Failed: " + se.getMessage();
            addFacesMessage(FacesMessage.SEVERITY_ERROR, "Authentication Error", errorMessage);
        } catch (Exception ex) {
            this.errorMessage = "Ingestion Failed: " + ex.getMessage();
            addFacesMessage(FacesMessage.SEVERITY_ERROR, "Processing Error", errorMessage);
        }
    }

    /**
     * Resets the form fields to blank values.
     */
    public void clearForm() {
        this.meterId = "";
        this.rawPayload = "";
        this.authToken = "";
        this.statusMessage = null;
        this.errorMessage = null;
        this.lastReading = null;
    }

    /**
     * Populates form with sample telemetry data for quick testing.
     */
    public void loadSampleData() {
        this.meterId = "MTR-NORTH-IND-502";
        this.rawPayload = "kwh=842.10;voltage=400.0;current=62.8A;powerFactor=0.92;temperature=34C";
        this.authToken = AuthenticationDecorator.DEFAULT_AUTH_TOKEN;
        this.enableAuthentication = true;
        this.enableCompression = true;
        this.enableEncryption = true;
        this.statusMessage = "Loaded sample industrial smart meter telemetry.";
    }

    /**
     * Returns all ingested energy readings for the data table view.
     */
    public List<EnergyReading> getReadings() {
        return energyService.getAllReadings();
    }

    public long getTotalReadingsCount() {
        return energyService.getTotalReadingsCount();
    }

    private void addFacesMessage(FacesMessage.Severity severity, String summary, String detail) {
        FacesContext context = FacesContext.getCurrentInstance();
        if (context != null) {
            context.addMessage(null, new FacesMessage(severity, summary, detail));
        }
    }

    // --- Getters and Setters ---

    public String getMeterId() {
        return meterId;
    }

    public void setMeterId(String meterId) {
        this.meterId = meterId;
    }

    public String getRawPayload() {
        return rawPayload;
    }

    public void setRawPayload(String rawPayload) {
        this.rawPayload = rawPayload;
    }

    public String getAuthToken() {
        return authToken;
    }

    public void setAuthToken(String authToken) {
        this.authToken = authToken;
    }

    public boolean isEnableAuthentication() {
        return enableAuthentication;
    }

    public void setEnableAuthentication(boolean enableAuthentication) {
        this.enableAuthentication = enableAuthentication;
    }

    public boolean isEnableCompression() {
        return enableCompression;
    }

    public void setEnableCompression(boolean enableCompression) {
        this.enableCompression = enableCompression;
    }

    public boolean isEnableEncryption() {
        return enableEncryption;
    }

    public void setEnableEncryption(boolean enableEncryption) {
        this.enableEncryption = enableEncryption;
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

    public EnergyReading getLastReading() {
        return lastReading;
    }

    public void setLastReading(EnergyReading lastReading) {
        this.lastReading = lastReading;
    }
}
