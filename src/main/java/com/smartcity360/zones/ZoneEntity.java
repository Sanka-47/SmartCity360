package com.smartcity360.zones;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Feature B: ZoneEntity JPA Entity
 * Self-referencing entity modeling the hierarchical municipal graph:
 * City -> Districts -> Streets -> Buildings.
 */
@Entity
@Table(name = "hierarchical_zones")
public class ZoneEntity implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "zone_type", nullable = false, length = 20)
    private ZoneType zoneType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private ZoneEntity parent;

    @OneToMany(mappedBy = "parent", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<ZoneEntity> subZones = new ArrayList<>();

    @Column(name = "energy_usage", nullable = false)
    private double energyUsage = 0.0;

    @Column(name = "power_active", nullable = false)
    private boolean powerActive = true;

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

    public ZoneEntity() {
    }

    public ZoneEntity(String name, ZoneType zoneType, ZoneEntity parent, double energyUsage) {
        this.name = name;
        this.zoneType = zoneType;
        this.parent = parent;
        this.energyUsage = energyUsage;
        this.powerActive = true;
    }

    public void addSubZone(ZoneEntity subZone) {
        subZones.add(subZone);
        subZone.setParent(this);
    }

    public void removeSubZone(ZoneEntity subZone) {
        subZones.remove(subZone);
        subZone.setParent(null);
    }

    // Getters and Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ZoneType getZoneType() {
        return zoneType;
    }

    public void setZoneType(ZoneType zoneType) {
        this.zoneType = zoneType;
    }

    public ZoneEntity getParent() {
        return parent;
    }

    public void setParent(ZoneEntity parent) {
        this.parent = parent;
    }

    public List<ZoneEntity> getSubZones() {
        return subZones;
    }

    public void setSubZones(List<ZoneEntity> subZones) {
        this.subZones = subZones;
    }

    public double getEnergyUsage() {
        return energyUsage;
    }

    public void setEnergyUsage(double energyUsage) {
        this.energyUsage = energyUsage;
    }

    public boolean isPowerActive() {
        return powerActive;
    }

    public void setPowerActive(boolean powerActive) {
        this.powerActive = powerActive;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    @Override
    public String toString() {
        return "ZoneEntity{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", zoneType=" + zoneType +
                ", parentId=" + (parent != null ? parent.getId() : "null") +
                ", energyUsage=" + energyUsage +
                ", powerActive=" + powerActive +
                '}';
    }
}
