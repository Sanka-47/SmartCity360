package com.smartcity360.zones;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Composite Pattern: Composite (Container) Node
 * Represents non-terminal structural zones (City, District, Street) that aggregate
 * child zones or buildings in a part-whole hierarchy.
 */
public class CompositeZone implements CityComponent {

    private static final Logger LOGGER = Logger.getLogger(CompositeZone.class.getName());

    private Long id;
    private String name;
    private ZoneType zoneType;
    private boolean powerActive;
    private final List<CityComponent> children = new ArrayList<>();

    public CompositeZone(String name, ZoneType zoneType) {
        this(null, name, zoneType, true);
    }

    public CompositeZone(Long id, String name, ZoneType zoneType) {
        this(id, name, zoneType, true);
    }

    public CompositeZone(Long id, String name, ZoneType zoneType, boolean powerActive) {
        if (zoneType == ZoneType.BUILDING) {
            throw new IllegalArgumentException("CompositeZone cannot be of leaf type BUILDING. Use Building class instead.");
        }
        this.id = id;
        this.name = name;
        this.zoneType = zoneType;
        this.powerActive = powerActive;
    }

    /**
     * Adds a child component (CompositeZone or Building) into this container.
     */
    public void add(CityComponent component) {
        if (component != null && !children.contains(component)) {
            children.add(component);
        }
    }

    /**
     * Removes a child component from this container.
     */
    public void remove(CityComponent component) {
        if (component != null) {
            children.remove(component);
        }
    }

    /**
     * Returns an unmodifiable list of child components.
     */
    public List<CityComponent> getChildren() {
        return Collections.unmodifiableList(children);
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
        return zoneType;
    }

    public void setZoneType(ZoneType zoneType) {
        this.zoneType = zoneType;
    }

    @Override
    public boolean isPowerActive() {
        return powerActive;
    }

    public void setPowerActive(boolean powerActive) {
        this.powerActive = powerActive;
    }

    @Override
    public void displayDetails() {
        LOGGER.log(Level.INFO, "[CONTAINER: {0}] ID={1}, Name=''{2}'', Power={3}, ChildrenCount={4}, TotalUsage={5} kWh",
                new Object[]{zoneType, id, name, powerActive ? "ON" : "OFF", children.size(), reportUsage()});

        // Recursively trigger display on all child components
        for (CityComponent child : children) {
            child.displayDetails();
        }
    }

    @Override
    public void shutdownPower() {
        this.powerActive = false;
        LOGGER.log(Level.INFO, "==> Triggering recursive POWER SHUTDOWN for {0} [{1}] (ID: {2})",
                new Object[]{zoneType, name, id});

        // Recursively shut down power across all child components
        for (CityComponent child : children) {
            child.shutdownPower();
        }
    }

    @Override
    public double reportUsage() {
        if (!powerActive) {
            return 0.0;
        }

        // Recursively sum energy usage of all children
        return children.stream()
                .mapToDouble(CityComponent::reportUsage)
                .sum();
    }

    @Override
    public String toString() {
        return "CompositeZone{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", zoneType=" + zoneType +
                ", powerActive=" + powerActive +
                ", childCount=" + children.size() +
                ", totalUsage=" + reportUsage() + " kWh" +
                '}';
    }
}
