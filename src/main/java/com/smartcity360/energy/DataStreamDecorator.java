package com.smartcity360.energy;

/**
 * Abstract Decorator class for the DataStream hierarchy.
 * Maintains a protected reference to a wrapped DataStream instance and delegates
 * the default read/write operations to it.
 */
public abstract class DataStreamDecorator implements DataStream {

    protected DataStream wrappedStream;

    public DataStreamDecorator(DataStream wrappedStream) {
        if (wrappedStream == null) {
            throw new IllegalArgumentException("Wrapped DataStream cannot be null");
        }
        this.wrappedStream = wrappedStream;
    }

    @Override
    public String readStream() {
        return wrappedStream.readStream();
    }

    @Override
    public void writeStream(String data) {
        wrappedStream.writeStream(data);
    }

    public DataStream getWrappedStream() {
        return wrappedStream;
    }
}
