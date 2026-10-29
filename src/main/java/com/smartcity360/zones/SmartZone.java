package com.smartcity360.zones;

import com.smartcity360.common.BaseEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * Feature B: Smart Zone Entity representing municipal partitions.
 */
@Entity
@Table(name = "zones")
public class SmartZone extends BaseEntity {

    @Column(name = "zone_code", nullable = false, unique = true, length = 20)
    private String zoneCode;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "description", length = 255)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ZoneStatus status = ZoneStatus.ACTIVE;

    @Column(name = "area_sq_km", nullable = false, precision = 8, scale = 2)
    private BigDecimal areaSqKm;

    @Column(name = "max_power_capacity_kwh", nullable = false, precision = 12, scale = 2)
    private BigDecimal maxPowerCapacityKwh;

    public SmartZone() {
    }

    public SmartZone(String zoneCode, String name, String description, ZoneStatus status,
                     BigDecimal areaSqKm, BigDecimal maxPowerCapacityKwh) {
        this.zoneCode = zoneCode;
        this.name = name;
        this.description = description;
        this.status = status;
        this.areaSqKm = areaSqKm;
        this.maxPowerCapacityKwh = maxPowerCapacityKwh;
    }

    public String getZoneCode() {
        return zoneCode;
    }

    public void setZoneCode(String zoneCode) {
        this.zoneCode = zoneCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ZoneStatus getStatus() {
        return status;
    }

    public void setStatus(ZoneStatus status) {
        this.status = status;
    }

    public BigDecimal getAreaSqKm() {
        return areaSqKm;
    }

    public void setAreaSqKm(BigDecimal areaSqKm) {
        this.areaSqKm = areaSqKm;
    }

    public BigDecimal getMaxPowerCapacityKwh() {
        return maxPowerCapacityKwh;
    }

    public void setMaxPowerCapacityKwh(BigDecimal maxPowerCapacityKwh) {
        this.maxPowerCapacityKwh = maxPowerCapacityKwh;
    }
}
