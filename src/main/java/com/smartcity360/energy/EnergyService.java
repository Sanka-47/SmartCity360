package com.smartcity360.energy;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Service Layer for Feature A: Energy Meter Data Streams.
 * Orchestrates the DataStream decorator pipeline for authenticating, compressing,
 * encrypting, and persisting energy telemetry readings.
 */
@ApplicationScoped
public class EnergyService {

    private static final Logger LOGGER = Logger.getLogger(EnergyService.class.getName());

    public static final String SERVER_AUTH_TOKEN = "CITY360_ENERGY_STREAM_TOKEN_2026";

    @Inject
    private EnergyReadingRepository repository;

    public EnergyService() {
    }

    public EnergyService(EnergyReadingRepository repository) {
        this.repository = repository;
    }

    /**
     * Ingests raw telemetry data using the Decorator Pattern pipeline.
     *
     * @param meterId Smart meter identifier
     * @param rawPayload Plain text telemetry data (e.g. voltage, kWh, amperage)
     * @param authenticate Whether to validate authentication headers
     * @param clientAuthToken Security token provided by the client/sensor
     * @param compress Whether to compress the payload using GZIP
     * @param encrypt Whether to encrypt the payload using AES-128
     * @return Persisted EnergyReading entity
     */
    @Transactional
    public EnergyReading ingestTelemetry(String meterId,
                                         String rawPayload,
                                         boolean authenticate,
                                         String clientAuthToken,
                                         boolean compress,
                                         boolean encrypt) {
        if (meterId == null || meterId.isBlank()) {
            throw new IllegalArgumentException("Meter ID cannot be null or empty");
        }
        if (rawPayload == null || rawPayload.isBlank()) {
            throw new IllegalArgumentException("Raw telemetry payload cannot be null or empty");
        }

        LOGGER.log(Level.INFO, "Processing telemetry ingestion for meter [{0}]. Auth={1}, Compress={2}, Encrypt={3}",
                new Object[]{meterId, authenticate, compress, encrypt});

        // 1. Core Component
        BaseEnergyMeterStream baseStream = new BaseEnergyMeterStream();
        DataStream pipeline = baseStream;

        // 2. Attach Decorators in Pipeline Order
        if (encrypt) {
            pipeline = new EncryptionDecorator(pipeline);
        }
        if (compress) {
            pipeline = new CompressionDecorator(pipeline);
        }
        if (authenticate) {
            // Pipeline expects valid server token
            pipeline = new AuthenticationDecorator(pipeline, SERVER_AUTH_TOKEN);
        }

        // 3. Format input stream with client AUTH token if authentication is enabled
        String dataToWrite = rawPayload;
        if (authenticate && !rawPayload.startsWith(AuthenticationDecorator.AUTH_PREFIX)) {
            String token = (clientAuthToken != null) ? clientAuthToken : "";
            dataToWrite = AuthenticationDecorator.AUTH_PREFIX + token + AuthenticationDecorator.AUTH_DELIMITER + rawPayload;
        }

        // 4. Execute stream write through the decorator chain (validates auth, compresses, encrypts)
        pipeline.writeStream(dataToWrite);

        // 5. The base stream holds the final processed (secured / encoded) payload
        String processedPayload = baseStream.readStream();

        // 6. Build and persist EnergyReading
        EnergyReading reading = new EnergyReading(
                meterId,
                rawPayload,
                processedPayload,
                LocalDateTime.now()
        );

        EnergyReading saved = repository.save(reading);
        if (saved != null) {
            LOGGER.log(Level.INFO, "Persisted EnergyReading with ID: {0} for meter: {1}",
                    new Object[]{saved.getId(), saved.getMeterId()});
        }

        return saved != null ? saved : reading;
    }

    /**
     * Convenience method to ingest telemetry with all security decorators enabled.
     */
    @Transactional
    public EnergyReading ingestTelemetry(String meterId, String rawPayload) {
        return ingestTelemetry(
                meterId,
                rawPayload,
                true,
                SERVER_AUTH_TOKEN,
                true,
                true
        );
    }

    /**
     * Reverses the decorator pipeline to decode/decrypt/decompress a processed payload.
     */
    public String decodeProcessedPayload(String processedPayload, boolean isEncrypted, boolean isCompressed) {
        BaseEnergyMeterStream baseStream = new BaseEnergyMeterStream(processedPayload);
        DataStream readPipeline = baseStream;

        if (isEncrypted) {
            readPipeline = new EncryptionDecorator(readPipeline);
        }
        if (isCompressed) {
            readPipeline = new CompressionDecorator(readPipeline);
        }

        return readPipeline.readStream();
    }

    public List<EnergyReading> getAllReadings() {
        return repository.findAll();
    }

    public Optional<EnergyReading> getReadingById(Long id) {
        return repository.findById(id);
    }

    public List<EnergyReading> getReadingsByMeter(String meterId) {
        return repository.findByMeterId(meterId);
    }

    @Transactional
    public boolean deleteReading(Long id) {
        return repository.deleteById(id);
    }

    public long getTotalReadingsCount() {
        return repository.count();
    }
}
