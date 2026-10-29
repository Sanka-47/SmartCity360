package com.smartcity360.streetlights;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.Collection;
import java.util.List;

/**
 * Feature D: JSF Managed Bean for Smart Street Light Simulator and Management Dashboard.
 * Bound to /streetlights.xhtml view.
 */
@Named("streetLightController")
@RequestScoped
public class StreetLightController implements Serializable {

    private static final long serialVersionUID = 1L;

    @Inject
    private StreetLightService streetLightService;

    // Simulation Form Inputs
    private int simulationCount = 10000;
    private String simulationModelKey = "URBAN-LED-PRO-100";
    private StreetLightService.SimulationSummary simulationSummary;

    // Manual Deployment Form Inputs
    private String poleCode = "POLE-" + System.currentTimeMillis() % 10000;
    private Double latitude = 40.712800;
    private Double longitude = -74.006000;
    private int brightness = 80;
    private String status = "ON";
    private String modelKey = "URBAN-LED-PRO-100";

    // Light list cache for the current request
    private List<StreetLight> streetLights;

    @PostConstruct
    public void init() {
        loadStreetLights();
    }

    public void loadStreetLights() {
        this.streetLights = streetLightService.getAllStreetLights();
    }

    /**
     * Action: Triggers a high-volume simulation of thousands of smart streetlights
     * and displays memory efficiency and total fleet power analytics.
     */
    public void runSimulation() {
        try {
            this.simulationSummary = streetLightService.simulateMassDeployment(simulationCount, simulationModelKey);
            addMessage(FacesMessage.SEVERITY_INFO, "Simulation Complete",
                    String.format("Successfully simulated %,d streetlights using flyweight model [%s] in %d ms (%.1f%% memory saved).",
                            simulationCount, simulationModelKey, simulationSummary.executionTimeMs(), simulationSummary.memorySavingsPercentage()));
        } catch (Exception e) {
            addMessage(FacesMessage.SEVERITY_ERROR, "Simulation Failed", e.getMessage());
        }
    }

    /**
     * Action: Deploys a new physical streetlight into the smart city database.
     */
    public void deployLight() {
        try {
            StreetLight created = streetLightService.deployStreetLight(
                    poleCode, latitude, longitude, brightness, status, modelKey
            );
            addMessage(FacesMessage.SEVERITY_INFO, "Streetlight Deployed",
                    "Pole [" + created.getPoleCode() + "] registered successfully with model " + created.getProperties().getModelType());

            // Reset form for next entry
            this.poleCode = "POLE-" + System.currentTimeMillis() % 10000;
            this.brightness = 80;
            loadStreetLights();
        } catch (Exception e) {
            addMessage(FacesMessage.SEVERITY_ERROR, "Deployment Failed", e.getMessage());
        }
    }

    /**
     * Action: Adjusts brightness level for a specific streetlight pole.
     */
    public void adjustBrightness(Long id, int targetBrightness) {
        try {
            streetLightService.updateBrightness(id, targetBrightness);
            addMessage(FacesMessage.SEVERITY_INFO, "Brightness Adjusted",
                    "Light ID " + id + " brightness updated to " + targetBrightness + "%.");
            loadStreetLights();
        } catch (Exception e) {
            addMessage(FacesMessage.SEVERITY_ERROR, "Update Failed", e.getMessage());
        }
    }

    public void turnOff(Long id) {
        adjustBrightness(id, 0);
    }

    public void turnOn(Long id) {
        adjustBrightness(id, 100);
    }

    public void dimToFifty(Long id) {
        adjustBrightness(id, 50);
    }

    public void deleteLight(Long id) {
        try {
            boolean deleted = streetLightService.deleteStreetLight(id);
            if (deleted) {
                addMessage(FacesMessage.SEVERITY_INFO, "Light Deleted", "Streetlight ID " + id + " removed.");
            } else {
                addMessage(FacesMessage.SEVERITY_WARN, "Not Found", "Streetlight ID " + id + " could not be found.");
            }
            loadStreetLights();
        } catch (Exception e) {
            addMessage(FacesMessage.SEVERITY_ERROR, "Delete Failed", e.getMessage());
        }
    }

    /**
     * Returns the collection of distinct cached hardware models in the flyweight factory.
     */
    public Collection<SharedStreetLightProperties> getAvailableModels() {
        return streetLightService.getFactory().getAllCachedModels().values();
    }

    public int getCachedModelsCount() {
        return streetLightService.getFactory().getCachedModelsCount();
    }

    public double calculateTotalDeployedPower() {
        if (streetLights == null) return 0.0;
        return streetLights.stream()
                .mapToDouble(StreetLight::calculatePowerConsumption)
                .sum();
    }

    private void addMessage(FacesMessage.Severity severity, String summary, String detail) {
        FacesContext context = FacesContext.getCurrentInstance();
        if (context != null) {
            context.addMessage(null, new FacesMessage(severity, summary, detail));
        }
    }

    // Getters and Setters

    public int getSimulationCount() {
        return simulationCount;
    }

    public void setSimulationCount(int simulationCount) {
        this.simulationCount = simulationCount;
    }

    public String getSimulationModelKey() {
        return simulationModelKey;
    }

    public void setSimulationModelKey(String simulationModelKey) {
        this.simulationModelKey = simulationModelKey;
    }

    public StreetLightService.SimulationSummary getSimulationSummary() {
        return simulationSummary;
    }

    public String getPoleCode() {
        return poleCode;
    }

    public void setPoleCode(String poleCode) {
        this.poleCode = poleCode;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public int getBrightness() {
        return brightness;
    }

    public void setBrightness(int brightness) {
        this.brightness = brightness;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getModelKey() {
        return modelKey;
    }

    public void setModelKey(String modelKey) {
        this.modelKey = modelKey;
    }

    public List<StreetLight> getStreetLights() {
        return streetLights;
    }
}
