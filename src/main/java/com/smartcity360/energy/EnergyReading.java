package com.smartcity360.energy;

import com.smartcity360.zones.SmartZone;
import jakarta.persistence.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Feature A: Energy Reading Entity representing smart meter telemetry data streams.
 */
@Entity
@Table(name = "energy_readings")
public class EnergyReading implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "meter_id", nullable = false, length = 50)
    private String meterId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "zone_id", nullable = false)
    private SmartZone zone;

    @Column(name = "kwh_reading", nullable = false, precision = 10, scale = 4)
    private BigDecimal kwhReading;

    @Column(name = "voltage", nullable = false, precision = 6, scale = 2)
    private BigDecimal voltage = new BigDecimal("230.00");

    @Column(name = "current_amperes", nullable = false, precision = 6, scale = 2)
    private BigDecimal currentAmperes = BigDecimal.ZERO;

    @Column(name = "power_factor", nullable = false, precision = 4, scale = 2)
    private BigDecimal powerFactor = new BigDecimal("0.95");

    @Column(name = "recorded_at", nullable = false)
    private LocalDateTime recordedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        if (this.recordedAt == null) {
            this.recordedAt = LocalDateTime.now();
        }
    }

    public EnergyReading() {
    }

    public EnergyReading(String meterId, SmartZone zone, BigDecimal kwhReading,
                         BigDecimal voltage, BigDecimal currentAmperes, BigDecimal powerFactor,
                         LocalDateTime recordedAt) {
        this.meterId = meterId;
        this.zone = zone;
        this.kwhReading = kwhReading;
        this.voltage = voltage;
        this.currentAmperes = currentAmperes;
        this.powerFactor = powerFactor;
        this.recordedAt = recordedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMeterId() {
        return meterId;
    }

    public void setMeterId(String meterId) {
        this.meterId = meterId;
    }

    public SmartZone getZone() {
        return zone;
    }

    public void setZone(SmartZone zone) {
        this.zone = zone;
    }

    public BigDecimal getKwhReading() {
        return kwhReading;
    }

    public void setKwhReading(BigDecimal kwhReading) {
        this.kwhReading = kwhReading;
    }

    public BigDecimal getVoltage() {
        return voltage;
    }

    public void setVoltage(BigDecimal voltage) {
        this.voltage = voltage;
    }

    public BigDecimal getCurrentAmperes() {
        return currentAmperes;
    }

    public void setCurrentAmperes(BigDecimal currentAmperes) {
        this.currentAmperes = currentAmperes;
    }

    public BigDecimal getPowerFactor() {
        return powerFactor;
    }

    public void setPowerFactor(BigDecimal powerFactor) {
        this.powerFactor = powerFactor;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(LocalDateTime recordedAt) {
        this.recordedAt = recordedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
