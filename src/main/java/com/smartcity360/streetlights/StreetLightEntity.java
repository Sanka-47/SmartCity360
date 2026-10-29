package com.smartcity360.streetlights;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Feature D: StreetLightEntity JPA Entity
 * Stores the unique, extrinsic state of physical smart streetlights in MySQL:
 * coordinates, operational status, brightness, and reference key to shared flyweight properties.
 */
@Entity
@Table(name = "smart_streetlights")
public class StreetLightEntity implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pole_code", nullable = false, unique = true, length = 50)
    private String poleCode;

    @Column(name = "latitude", nullable = false)
    private Double latitude;

    @Column(name = "longitude", nullable = false)
    private Double longitude;

    @Column(name = "current_brightness", nullable = false)
    private int currentBrightness = 0; // 0 to 100

    @Column(name = "status", nullable = false, length = 20)
    private String status = "OFF"; // ON, OFF, DIMMED, FAULT

    @Column(name = "model_key", nullable = false, length = 50)
    private String modelKey; // Key pointing to SharedStreetLightProperties

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public StreetLightEntity() {
    }

    public StreetLightEntity(String poleCode, Double latitude, Double longitude, int currentBrightness, String status, String modelKey) {
        this.poleCode = poleCode;
        this.latitude = latitude;
        this.longitude = longitude;
        this.currentBrightness = currentBrightness;
        this.status = status;
        this.modelKey = modelKey;
    }

    // Getters and Setters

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

    public String getModelKey() {
        return modelKey;
    }

    public void setModelKey(String modelKey) {
        this.modelKey = modelKey;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    @Override
    public String toString() {
        return "StreetLightEntity{" +
                "id=" + id +
                ", poleCode='" + poleCode + '\'' +
                ", latitude=" + latitude +
                ", longitude=" + longitude +
                ", currentBrightness=" + currentBrightness +
                ", status='" + status + '\'' +
                ", modelKey='" + modelKey + '\'' +
                '}';
    }
}
