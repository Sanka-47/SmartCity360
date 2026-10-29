package com.smartcity360.zones;

/**
 * Composite Pattern: Component Interface
 * Defines common operations for both composite zones (City, District, Street)
 * and leaf nodes (Building) across the municipal smart grid.
 */
public interface CityComponent {

    /**
     * Unique identifier of the component.
     */
    Long getId();

    /**
     * Name of the municipal entity.
     */
    String getName();

    /**
     * Tier classification (City, District, Street, Building).
     */
    ZoneType getZoneType();

    /**
     * Whether the power grid is currently active for this component.
     */
    boolean isPowerActive();

    /**
     * Displays/logs the structural details, hierarchy tier, and status.
     */
    void displayDetails();

    /**
     * Cuts off power supply recursively down the smart zone hierarchy.
     */
    void shutdownPower();

    /**
     * Calculates and reports the total energy consumption (kWh).
     *
     * @return Current energy usage in kWh
     */
    double reportUsage();
}
