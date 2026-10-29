package com.smartcity360.zones;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Composite Pattern: Leaf Node
 * Represents individual structures (residential, commercial, industrial buildings, substations)
 * that consume power at the termination of the smart grid hierarchy.
 */
public class Building implements CityComponent {

    private static final Logger LOGGER = Logger.getLogger(Building.class.getName());

    private Long id;
    private String name;
    private double energyUsage;
    private boolean powerActive;

    public Building(String name, double energyUsage) {
        this(null, name, energyUsage, true);
    }

    public Building(Long id, String name, double energyUsage) {
        this(id, name, energyUsage, true);
    }

    public Building(Long id, String name, double energyUsage, boolean powerActive) {
        this.id = id;
        this.name = name;
        this.energyUsage = energyUsage;
        this.powerActive = powerActive;
    }

    @Override
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    @Override
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @Override
    public ZoneType getZoneType() {
        return ZoneType.BUILDING;
    }

    @Override
    public boolean isPowerActive() {
        return powerActive;
    }

    public void setPowerActive(boolean powerActive) {
        this.powerActive = powerActive;
    }

    public double getEnergyUsage() {
        return energyUsage;
    }

    public void setEnergyUsage(double energyUsage) {
        this.energyUsage = energyUsage;
    }

    @Override
    public void displayDetails() {
        LOGGER.log(Level.INFO, "  [LEAF: Building] ID={0}, Name=''{1}'', Power={2}, BaseUsage={3} kWh",
                new Object[]{id, name, powerActive ? "ON" : "OFF", energyUsage});
    }

    @Override
    public void shutdownPower() {
        this.powerActive = false;
        LOGGER.log(Level.INFO, "-> Power SHUT DOWN for Building [{0}] (ID: {1})", new Object[]{name, id});
    }

    @Override
    public double reportUsage() {
        // If power is shut down, consumption drops to 0.0 kWh
        return powerActive ? energyUsage : 0.0;
    }

    @Override
    public String toString() {
        return "Building{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", powerActive=" + powerActive +
                ", energyUsage=" + energyUsage + " kWh" +
                '}';
    }
}
