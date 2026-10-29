package com.smartcity360.energy;

/**
 * Core DataStream interface for the Decorator Pattern.
 * Defines the contract for reading from and writing to energy telemetry data streams.
 */
public interface DataStream {

    /**
     * Reads data from the stream pipeline.
     * Decorators may decompress, decrypt, or unwrap the data.
     *
     * @return Stream data string
     */
    String readStream();

    /**
     * Writes data into the stream pipeline.
     * Decorators may authenticate, compress, or encrypt the data.
     *
     * @param data Raw or intermediate telemetry data to write
     */
    void writeStream(String data);
}
