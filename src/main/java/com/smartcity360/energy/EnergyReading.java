package com.smartcity360.energy;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Feature A: EnergyReading JPA Entity
 * Represents raw and processed telemetry data streams ingested from smart energy meters.
 */
@Entity
@Table(name = "energy_readings")
public class EnergyReading implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "meter_id", nullable = false, length = 50)
    private String meterId;

    @Column(name = "raw_payload", nullable = false, columnDefinition = "TEXT")
    private String rawPayload;

    @Column(name = "processed_payload", nullable = false, columnDefinition = "TEXT")
    private String processedPayload;

    @Column(name = "timestamp", nullable = false)
    private LocalDateTime timestamp;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        if (this.timestamp == null) {
            this.timestamp = LocalDateTime.now();
        }
    }

    public EnergyReading() {
    }

    public EnergyReading(String meterId, String rawPayload, String processedPayload, LocalDateTime timestamp) {
        this.meterId = meterId;
        this.rawPayload = rawPayload;
        this.processedPayload = processedPayload;
        this.timestamp = timestamp != null ? timestamp : LocalDateTime.now();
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

    public String getRawPayload() {
        return rawPayload;
    }

    public void setRawPayload(String rawPayload) {
        this.rawPayload = rawPayload;
    }

    public String getProcessedPayload() {
        return processedPayload;
    }

    public void setProcessedPayload(String processedPayload) {
        this.processedPayload = processedPayload;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "EnergyReading{" +
                "id=" + id +
                ", meterId='" + meterId + '\'' +
                ", timestamp=" + timestamp +
                ", rawPayloadLength=" + (rawPayload != null ? rawPayload.length() : 0) +
                ", processedPayloadLength=" + (processedPayload != null ? processedPayload.length() : 0) +
                '}';
    }
}
