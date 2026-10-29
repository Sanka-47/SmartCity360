package com.smartcity360.zones;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.List;

/**
 * Controller Layer: JSF Managed Bean for Feature B (Smart Zones).
 * Renders the hierarchical tree structure and handles administrative actions
 * such as recursive zone power shutdowns via Jakarta Faces.
 */
@Named("zoneController")
@RequestScoped
public class ZoneController implements Serializable {

    @Inject
    private ZoneService zoneService;

    // View state
    private CityComponent rootComponent;
    private List<ZoneEntity> allZones;
    private Long selectedZoneId;
    private double totalCityUsage;

    // Status feedback
    private String statusMessage;
    private String errorMessage;

    // Creation form model
    private String newName;
    private ZoneType newType = ZoneType.BUILDING;
    private Long newParentId;
    private double newEnergyUsage = 100.0;

    @PostConstruct
    public void init() {
        refreshView();
    }

    public void refreshView() {
        try {
            this.allZones = zoneService.getAllZones();
            this.rootComponent = zoneService.buildFullCompositeTree();
            this.totalCityUsage = rootComponent.reportUsage();
        } catch (Exception e) {
            this.errorMessage = "Failed to load zone hierarchy: " + e.getMessage();
        }
    }

    /**
     * Action to trigger recursive power shutdown on the selected zone container or leaf.
     */
    public void shutdownSelectedZone() {
        this.statusMessage = null;
        this.errorMessage = null;

        if (selectedZoneId == null) {
            this.errorMessage = "Please select a zone to shut down.";
            addFacesMessage(FacesMessage.SEVERITY_WARN, "Selection Required", errorMessage);
            return;
        }

        try {
            zoneService.shutdownZonePower(selectedZoneId);
            this.statusMessage = "Recursive power shutdown successfully executed for Zone ID #" + selectedZoneId;
            addFacesMessage(FacesMessage.SEVERITY_INFO, "Shutdown Complete", statusMessage);
            refreshView();
        } catch (Exception e) {
            this.errorMessage = "Shutdown failed: " + e.getMessage();
            addFacesMessage(FacesMessage.SEVERITY_ERROR, "Error", errorMessage);
        }
    }

    /**
     * Action to restore power across a zone container or leaf.
     */
    public void restoreSelectedZone() {
        this.statusMessage = null;
        this.errorMessage = null;

        if (selectedZoneId == null) {
            this.errorMessage = "Please select a zone to restore.";
            addFacesMessage(FacesMessage.SEVERITY_WARN, "Selection Required", errorMessage);
            return;
        }

        try {
            zoneService.restoreZonePower(selectedZoneId);
            this.statusMessage = "Power successfully restored for Zone ID #" + selectedZoneId;
            addFacesMessage(FacesMessage.SEVERITY_INFO, "Power Restored", statusMessage);
            refreshView();
        } catch (Exception e) {
            this.errorMessage = "Power restore failed: " + e.getMessage();
            addFacesMessage(FacesMessage.SEVERITY_ERROR, "Error", errorMessage);
        }
    }

    /**
     * Action to create a new hierarchical zone or building.
     */
    public void createZone() {
        try {
            if (newName == null || newName.trim().isEmpty()) {
                throw new IllegalArgumentException("Zone name is required.");
            }

            ZoneEntity created = zoneService.createZone(newName.trim(), newType, newParentId, newEnergyUsage);
            this.statusMessage = String.format("Added %s '%s' (ID #%d) successfully.", created.getZoneType(), created.getName(), created.getId());
            addFacesMessage(FacesMessage.SEVERITY_INFO, "Created", statusMessage);

            // Reset form
            this.newName = "";
            this.newEnergyUsage = 0.0;
            refreshView();
        } catch (Exception e) {
            this.errorMessage = "Failed to create zone: " + e.getMessage();
            addFacesMessage(FacesMessage.SEVERITY_ERROR, "Creation Error", errorMessage);
        }
    }

    public ZoneType[] getAvailableZoneTypes() {
        return ZoneType.values();
    }

    private void addFacesMessage(FacesMessage.Severity severity, String summary, String detail) {
        FacesContext context = FacesContext.getCurrentInstance();
        if (context != null) {
            context.addMessage(null, new FacesMessage(severity, summary, detail));
        }
    }

    // Getters and Setters

    public CityComponent getRootComponent() {
        return rootComponent;
    }

    public List<ZoneEntity> getAllZones() {
        return allZones;
    }

    public Long getSelectedZoneId() {
        return selectedZoneId;
    }

    public void setSelectedZoneId(Long selectedZoneId) {
        this.selectedZoneId = selectedZoneId;
    }

    public double getTotalCityUsage() {
        return totalCityUsage;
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

    public String getNewName() {
        return newName;
    }

    public void setNewName(String newName) {
        this.newName = newName;
    }

    public ZoneType getNewType() {
        return newType;
    }

    public void setNewType(ZoneType newType) {
        this.newType = newType;
    }

    public Long getNewParentId() {
        return newParentId;
    }

    public void setNewParentId(Long newParentId) {
        this.newParentId = newParentId;
    }

    public double getNewEnergyUsage() {
        return newEnergyUsage;
    }

    public void setNewEnergyUsage(double newEnergyUsage) {
        this.newEnergyUsage = newEnergyUsage;
    }
}
