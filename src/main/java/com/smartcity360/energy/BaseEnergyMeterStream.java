package com.smartcity360.energy;

/**
 * Concrete Component in the Decorator Pattern.
 * Handles the raw string telemetry data received from energy meters.
 */
public class BaseEnergyMeterStream implements DataStream {

    private String buffer;

    public BaseEnergyMeterStream() {
        this.buffer = "";
    }

    public BaseEnergyMeterStream(String initialData) {
        this.buffer = initialData != null ? initialData : "";
    }

    @Override
    public String readStream() {
        return this.buffer;
    }

    @Override
    public void writeStream(String data) {
        this.buffer = data != null ? data : "";
    }
}
