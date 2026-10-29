package com.smartcity360.streetlights;

import java.io.Serializable;
import java.util.Objects;

/**
 * Feature D: Flyweight Intrinsic State
 * Immutable shared properties representing the hardware specification of a streetlight model.
 * Intrinsic state is independent of the streetlight's location or dynamic status.
 * Multiple physical streetlights (extrinsic state) share a single reference to this object.
 */
public final class SharedStreetLightProperties implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String modelType;
    private final int wattage;
    private final String ledManufacturer;
    private final String defaultFirmware;
    private final int lumenOutput;
    private final int colorTemperatureKelvin;

    public SharedStreetLightProperties(String modelType, int wattage, String ledManufacturer,
                                       String defaultFirmware, int lumenOutput, int colorTemperatureKelvin) {
        this.modelType = Objects.requireNonNull(modelType, "modelType must not be null");
        this.wattage = wattage;
        this.ledManufacturer = Objects.requireNonNull(ledManufacturer, "ledManufacturer must not be null");
        this.defaultFirmware = Objects.requireNonNull(defaultFirmware, "defaultFirmware must not be null");
        this.lumenOutput = lumenOutput;
        this.colorTemperatureKelvin = colorTemperatureKelvin;
    }

    public SharedStreetLightProperties(String modelType, int wattage, String ledManufacturer, String defaultFirmware) {
        this(modelType, wattage, ledManufacturer, defaultFirmware, wattage * 110, 4000);
    }

    public String getModelType() {
        return modelType;
    }

    public int getWattage() {
        return wattage;
    }

    public String getLedManufacturer() {
        return ledManufacturer;
    }

    public String getDefaultFirmware() {
        return defaultFirmware;
    }

    public int getLumenOutput() {
        return lumenOutput;
    }

    public int getColorTemperatureKelvin() {
        return colorTemperatureKelvin;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SharedStreetLightProperties that = (SharedStreetLightProperties) o;
        return wattage == that.wattage &&
                lumenOutput == that.lumenOutput &&
                colorTemperatureKelvin == that.colorTemperatureKelvin &&
                Objects.equals(modelType, that.modelType) &&
                Objects.equals(ledManufacturer, that.ledManufacturer) &&
                Objects.equals(defaultFirmware, that.defaultFirmware);
    }

    @Override
    public int hashCode() {
        return Objects.hash(modelType, wattage, ledManufacturer, defaultFirmware, lumenOutput, colorTemperatureKelvin);
    }

    @Override
    public String toString() {
        return "SharedStreetLightProperties{" +
                "modelType='" + modelType + '\'' +
                ", wattage=" + wattage + "W" +
                ", ledManufacturer='" + ledManufacturer + '\'' +
                ", defaultFirmware='" + defaultFirmware + '\'' +
                ", lumenOutput=" + lumenOutput + "lm" +
                ", colorTemperatureKelvin=" + colorTemperatureKelvin + "K" +
                '}';
    }
}
