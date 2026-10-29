package com.smartcity360.energy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Concrete Decorator: CompressionDecorator
 * Compresses telemetry data strings using GZIP during writeStream operations
 * and decompresses telemetry data strings during readStream operations.
 */
public class CompressionDecorator extends DataStreamDecorator {

    private static final String PREFIX = "CMP:";

    public CompressionDecorator(DataStream wrappedStream) {
        super(wrappedStream);
    }

    @Override
    public void writeStream(String data) {
        if (data == null || data.isEmpty()) {
            super.writeStream(data);
            return;
        }
        String compressed = compress(data);
        super.writeStream(compressed);
    }

    @Override
    public String readStream() {
        String data = super.readStream();
        if (data == null || !data.startsWith(PREFIX)) {
            return data;
        }
        return decompress(data);
    }

    private String compress(String input) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            try (GZIPOutputStream gzipOut = new GZIPOutputStream(baos)) {
                gzipOut.write(input.getBytes(StandardCharsets.UTF_8));
            }
            byte[] compressedBytes = baos.toByteArray();
            return PREFIX + Base64.getEncoder().encodeToString(compressedBytes);
        } catch (Exception e) {
            throw new RuntimeException("Compression failed in telemetry stream", e);
        }
    }

    private String decompress(String compressedWithPrefix) {
        try {
            String base64Content = compressedWithPrefix.substring(PREFIX.length());
            byte[] compressedBytes = Base64.getDecoder().decode(base64Content);
            ByteArrayInputStream bais = new ByteArrayInputStream(compressedBytes);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            try (GZIPInputStream gzipIn = new GZIPInputStream(bais)) {
                byte[] buffer = new byte[1024];
                int len;
                while ((len = gzipIn.read(buffer)) > 0) {
                    baos.write(buffer, 0, len);
                }
            }
            return baos.toString(StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException("Decompression failed in telemetry stream", e);
        }
    }
}
