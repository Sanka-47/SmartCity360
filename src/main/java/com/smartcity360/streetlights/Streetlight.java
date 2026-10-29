package com.smartcity360.streetlights;

import com.smartcity360.common.BaseEntity;
import com.smartcity360.zones.SmartZone;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Feature D: Streetlight Entity for Municipal Lighting and Simulator Controls.
 */
@Entity
@Table(name = "streetlights")
public class Streetlight extends BaseEntity {

    @Column(name = "pole_code", nullable = false, unique = true, length = 50)
    private String poleCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "zone_id", nullable = false)
    private SmartZone zone;

    @Column(name = "brightness_level", nullable = false)
    private int brightnessLevel = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StreetlightStatus status = StreetlightStatus.OFF;

    @Column(name = "power_watts", nullable = false, precision = 6, scale = 2)
    private BigDecimal powerWatts = new BigDecimal("150.00");

    @Column(name = "latitude", precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "last_ping_at")
    private LocalDateTime lastPingAt;

    public Streetlight() {
    }

    public Streetlight(String poleCode, SmartZone zone, int brightnessLevel,
                       StreetlightStatus status, BigDecimal powerWatts) {
        this.poleCode = poleCode;
        this.zone = zone;
        this.brightnessLevel = brightnessLevel;
        this.status = status;
        this.powerWatts = powerWatts;
        this.lastPingAt = LocalDateTime.now();
    }

    public String getPoleCode() {
        return poleCode;
    }

    public void setPoleCode(String poleCode) {
        this.poleCode = poleCode;
    }

    public SmartZone getZone() {
        return zone;
    }

    public void setZone(SmartZone zone) {
        this.zone = zone;
    }

    public int getBrightnessLevel() {
        return brightnessLevel;
    }

    public void setBrightnessLevel(int brightnessLevel) {
        this.brightnessLevel = brightnessLevel;
    }

    public StreetlightStatus getStatus() {
        return status;
    }

    public void setStatus(StreetlightStatus status) {
        this.status = status;
    }

    public BigDecimal getPowerWatts() {
        return powerWatts;
    }

    public void setPowerWatts(BigDecimal powerWatts) {
        this.powerWatts = powerWatts;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public void setLatitude(BigDecimal latitude) {
        this.latitude = latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public void setLongitude(BigDecimal longitude) {
        this.longitude = longitude;
    }

    public LocalDateTime getLastPingAt() {
        return lastPingAt;
    }

    public void setLastPingAt(LocalDateTime lastPingAt) {
        this.lastPingAt = lastPingAt;
    }
}
