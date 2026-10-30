package com.smartcity360.streetlights;

import java.io.Serializable;
import java.util.Objects;

/**
 * Feature D: Flyweight Client / Context Object
 * Combines extrinsic state (unique to each physical installation, such as pole code,
 * geographic coordinates, current brightness, and operational status) with a reference
 * to the shared intrinsic flyweight properties (hardware specs, wattage, manufacturer).
 */
public class StreetLight implements Serializable {

    private static final long serialVersionUID = 1L;

    // Extrinsic State (unique per streetlight pole in the city)
    private Long id;
    private String poleCode;
    private Double latitude;
    private Double longitude;
    private int currentBrightness; // 0 to 100%
    private String status;         // "ON", "OFF", "DIMMED", "FAULT"

    // Intrinsic State Reference (shared across thousands of light poles)
    private final SharedStreetLightProperties properties;

    public StreetLight(Long id, String poleCode, Double latitude, Double longitude,
                       int currentBrightness, String status, SharedStreetLightProperties properties) {
        this.id = id;
        this.poleCode = poleCode;
        this.latitude = latitude;
        this.longitude = longitude;
        this.currentBrightness = Math.max(0, Math.min(100, currentBrightness));
        this.status = (status != null && !status.isBlank()) ? status : "OFF";
        this.properties = Objects.requireNonNull(properties, "SharedStreetLightProperties must not be null");
    }

    public StreetLight(String poleCode, Double latitude, Double longitude,
                       int currentBrightness, SharedStreetLightProperties properties) {
        this(null, poleCode, latitude, longitude, currentBrightness,
                (currentBrightness == 0 ? "OFF" : (currentBrightness < 100 ? "DIMMED" : "ON")),
                properties);
    }

    /**
     * Calculates the real-time power consumption in Watts based on the intrinsic wattage rating
     * scaled by the current extrinsic brightness percentage.
     *
     * @return Power consumption in Watts (W)
     */
    public double calculatePowerConsumption() {
        if ("OFF".equalsIgnoreCase(status) || currentBrightness == 0) {
            return 0.0;
        }
        return (properties.getWattage() * currentBrightness) / 100.0;
    }

    /**
     * Adjusts the extrinsic brightness and updates the operational status accordingly.
     *
     * @param brightness Percentage between 0 and 100
     */
    public void setBrightness(int brightness) {
        this.currentBrightness = Math.max(0, Math.min(100, brightness));
        if ("FAULT".equalsIgnoreCase(this.status)) {
            return; // Retain FAULT status if equipment has an active alarm
        }
        if (this.currentBrightness == 0) {
            this.status = "OFF";
        } else if (this.currentBrightness < 100) {
            this.status = "DIMMED";
        } else {
            this.status = "ON";
        }
    }

    public void turnOn() {
        setBrightness(100);
    }

    public void turnOff() {
        setBrightness(0);
    }

    public void dim(int brightness) {
        setBrightness(brightness);
    }

    // Extrinsic Getters & Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public int getCurrentBrightness() {
        return currentBrightness;
    }

    public void setCurrentBrightness(int currentBrightness) {
        this.currentBrightness = currentBrightness;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    // Flyweight Intrinsic Reference Getter

    public SharedStreetLightProperties getProperties() {
        return properties;
    }

    /**
     * Convenience display representation for logging and monitoring dashboards.
     */
    public String displayDetails() {
        return String.format(
                "[StreetLight %s] Pos=(%.6f, %.6f) | State=%s (%d%%) | RealtimePower=%.1fW | Model=%s (%dW, %s, FW:%s)",
                poleCode, latitude, longitude, status, currentBrightness, calculatePowerConsumption(),
                properties.getModelType(), properties.getWattage(), properties.getLedManufacturer(), properties.getDefaultFirmware()
        );
    }

    @Override
    public String toString() {
        return "StreetLight{" +
                "id=" + id +
                ", poleCode='" + poleCode + '\'' +
                ", latitude=" + latitude +
                ", longitude=" + longitude +
                ", currentBrightness=" + currentBrightness +
                ", status='" + status + '\'' +
                ", properties=" + properties +
                '}';
    }
}
