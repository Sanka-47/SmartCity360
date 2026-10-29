package com.smartcity360.energy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Feature A: Energy Telemetry Decorator Pipeline Tests")
class EnergyDecoratorPipelineTest {

    @Test
    @DisplayName("BaseEnergyMeterStream should store and return raw string data")
    void testBaseStream() {
        BaseEnergyMeterStream baseStream = new BaseEnergyMeterStream();
        String rawData = "kwh=120.5;voltage=230";
        baseStream.writeStream(rawData);

        assertEquals(rawData, baseStream.readStream());
    }

    @Test
    @DisplayName("EncryptionDecorator should encrypt on write and decrypt on read")
    void testEncryptionDecorator() {
        BaseEnergyMeterStream baseStream = new BaseEnergyMeterStream();
        EncryptionDecorator encDecorator = new EncryptionDecorator(baseStream);

        String originalData = "kwh=250.75;meter=MTR-101;voltage=230.1";
        encDecorator.writeStream(originalData);

        // The underlying base stream buffer should contain the encrypted ciphertext
        String cipherText = baseStream.readStream();
        assertNotEquals(originalData, cipherText);
        assertTrue(cipherText.startsWith("ENC:"));

        // Reading via the decorator should decrypt back to original plain text
        String decrypted = encDecorator.readStream();
        assertEquals(originalData, decrypted);
    }

    @Test
    @DisplayName("CompressionDecorator should compress on write and decompress on read")
    void testCompressionDecorator() {
        BaseEnergyMeterStream baseStream = new BaseEnergyMeterStream();
        CompressionDecorator compDecorator = new CompressionDecorator(baseStream);

        String telemetry = "kwh=500.22;meter=MTR-COMPRESS;readings=[230,231,230,229,230,231,230,230]";
        compDecorator.writeStream(telemetry);

        String compressed = baseStream.readStream();
        assertNotEquals(telemetry, compressed);
        assertTrue(compressed.startsWith("CMP:"));

        String decompressed = compDecorator.readStream();
        assertEquals(telemetry, decompressed);
    }

    @Test
    @DisplayName("AuthenticationDecorator should accept valid tokens and reject invalid tokens")
    void testAuthenticationDecorator() {
        BaseEnergyMeterStream baseStream = new BaseEnergyMeterStream();
        AuthenticationDecorator authDecorator = new AuthenticationDecorator(baseStream, "VALID_TOKEN_999");

        // Valid stream with AUTH header
        String validStream = "AUTH:VALID_TOKEN_999|kwh=100;meter=MTR-AUTH";
        authDecorator.writeStream(validStream);
        assertEquals("kwh=100;meter=MTR-AUTH", baseStream.readStream());

        // Invalid stream with bad token
        String invalidStream = "AUTH:WRONG_TOKEN|kwh=100;meter=MTR-AUTH";
        assertThrows(SecurityException.class, () -> authDecorator.writeStream(invalidStream));

        // Malformed stream without delimiter
        assertThrows(SecurityException.class, () -> authDecorator.writeStream("AUTH:BAD_FORMAT_NO_PIPE"));
    }

    @Test
    @DisplayName("Full Chained Decorator Pipeline: Auth -> Compression -> Encryption")
    void testFullChainedPipeline() {
        BaseEnergyMeterStream baseStream = new BaseEnergyMeterStream();

        // Build decorator chain: Base -> Encryption -> Compression -> Authentication
        DataStream pipeline = new AuthenticationDecorator(
                new CompressionDecorator(
                        new EncryptionDecorator(baseStream)
                )
        );

        String rawTelemetry = "AUTH:CITY360_ENERGY_STREAM_TOKEN_2026|meter=MTR-001;kwh=314.15;voltage=230;amperes=15";
        pipeline.writeStream(rawTelemetry);

        // The base stream buffer contains the fully secured payload
        String securedPayload = baseStream.readStream();
        assertNotNull(securedPayload);
        assertTrue(securedPayload.startsWith("ENC:"));

        // Reverse read unwinds: Decrypt -> Decompress -> Authenticated Plain Text
        String decryptedPlain = pipeline.readStream();
        assertEquals("meter=MTR-001;kwh=314.15;voltage=230;amperes=15", decryptedPlain);
    }
}
