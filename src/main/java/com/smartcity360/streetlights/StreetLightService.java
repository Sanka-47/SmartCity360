package com.smartcity360.streetlights;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Feature D: StreetLightService
 * ApplicationScoped service that orchestrates the Flyweight pattern for municipal street lighting.
 * Manages database persistence via StreetLightRepository and runs high-scale simulations
 * using SharedStreetLightFactory to minimize heap memory allocation.
 */
@ApplicationScoped
public class StreetLightService implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(StreetLightService.class.getName());

    @Inject
    private StreetLightRepository repository;

    @Inject
    private SharedStreetLightFactory factory;

    public StreetLightService() {
    }

    public StreetLightService(StreetLightRepository repository, SharedStreetLightFactory factory) {
        this.repository = repository;
        this.factory = factory;
    }

    /**
     * Executes a mass deployment simulation of thousands of smart streetlights.
     * Demonstrates that regardless of how many thousands of light poles are instantiated,
     * they all share identical intrinsic hardware specification references in heap memory.
     *
     * @param count Number of streetlights to simulate (e.g., 10,000)
     * @param modelKey Hardware profile key (e.g., "URBAN-LED-PRO-100")
     * @return SimulationSummary detailing execution metrics and memory efficiency
     */
    public SimulationSummary simulateMassDeployment(int count, String modelKey) {
        long startTime = System.currentTimeMillis();

        final int targetCount = (count <= 0) ? 1000 : count;

        // 1. Retrieve the SINGLE shared flyweight instance from the factory pool
        SharedStreetLightProperties sharedFlyweight = factory.getProperties(modelKey);

        List<StreetLight> simulatedLights = new ArrayList<>(targetCount);
        double totalFleetPowerWatts = 0.0;

        // Base geographic anchor (e.g., City Center coordinates)
        final double baseLat = 40.7128;
        final double baseLng = -74.0060;

        // 2. Instantiate thousands of streetlight instances referencing the single shared flyweight
        for (int i = 1; i <= targetCount; i++) {
            // Extrinsic state unique to this installation
            String poleCode = String.format("SIM-LIGHT-%05d", i);
            double lat = baseLat + (i * 0.0001);
            double lng = baseLng + (i * 0.0001);
            int brightness = (i % 3 == 0) ? 60 : (i % 5 == 0 ? 0 : 100);
            String status = (brightness == 0) ? "OFF" : (brightness < 100 ? "DIMMED" : "ON");

            StreetLight light = new StreetLight(
                    (long) i,
                    poleCode,
                    lat,
                    lng,
                    brightness,
                    status,
                    sharedFlyweight // <-- Flyweight reference shared across all iterations
            );

            simulatedLights.add(light);
            totalFleetPowerWatts += light.calculatePowerConsumption();
        }

        long elapsedTimeMs = System.currentTimeMillis() - startTime;

        // 3. Verify Flyweight instance identity across the fleet
        long identicalReferenceCount = simulatedLights.stream()
                .filter(light -> light.getProperties() == sharedFlyweight)
                .count();

        // 4. Compute memory comparison
        SharedStreetLightFactory.MemorySavingsDto memorySavings = factory.estimateMemorySavings(targetCount);

        final double fleetPowerKw = totalFleetPowerWatts / 1000.0;
        LOGGER.info(() -> String.format(
                "Mass simulation of %d streetlights completed in %d ms. Identical flyweight references: %d/%d. Total Fleet Power: %.2f kW",
                targetCount, elapsedTimeMs, identicalReferenceCount, targetCount, fleetPowerKw
        ));

        return new SimulationSummary(
                targetCount,
                modelKey,
                sharedFlyweight.getModelType(),
                sharedFlyweight.getWattage(),
                sharedFlyweight.getLedManufacturer(),
                sharedFlyweight.getDefaultFirmware(),
                identicalReferenceCount,
                1, // Distinct intrinsic objects in memory for this simulation batch
                totalFleetPowerWatts,
                fleetPowerKw,
                memorySavings.estimatedUnoptimizedBytes(),
                memorySavings.estimatedOptimizedBytes(),
                memorySavings.percentageSaved(),
                elapsedTimeMs
        );
    }

    /**
     * Retrieves all persistent streetlights from MySQL and binds each extrinsic record
     * to its shared intrinsic hardware flyweight.
     */
    public List<StreetLight> getAllStreetLights() {
        List<StreetLightEntity> entities = repository.findAll();
        List<StreetLight> lights = new ArrayList<>(entities.size());
        for (StreetLightEntity entity : entities) {
            SharedStreetLightProperties props = factory.getProperties(entity.getModelKey());
            lights.add(mapEntityToModel(entity, props));
        }
        return Collections.unmodifiableList(lights);
    }

    /**
     * Retrieves a single streetlight by primary key with its flyweight properties attached.
     */
    public Optional<StreetLight> getStreetLightById(Long id) {
        return repository.findById(id)
                .map(entity -> mapEntityToModel(entity, factory.getProperties(entity.getModelKey())));
    }

    /**
     * Deploys a new smart streetlight record into MySQL and associates it with a flyweight model.
     */
    public StreetLight deployStreetLight(String poleCode, Double latitude, Double longitude,
                                         int brightness, String status, String modelKey) {
        if (modelKey == null || modelKey.isBlank()) {
            modelKey = "URBAN-LED-PRO-100";
        }
        if (status == null || status.isBlank()) {
            status = (brightness == 0) ? "OFF" : (brightness < 100 ? "DIMMED" : "ON");
        }

        StreetLightEntity entity = new StreetLightEntity(
                poleCode,
                latitude != null ? latitude : 40.7128,
                longitude != null ? longitude : -74.0060,
                brightness,
                status,
                modelKey
        );

        StreetLightEntity saved = repository.save(entity);
        return mapEntityToModel(saved, factory.getProperties(saved.getModelKey()));
    }

    /**
     * Updates extrinsic brightness and operational status in the database.
     */
    public void updateBrightness(Long id, int brightness) {
        int clamped = Math.max(0, Math.min(100, brightness));
        String status = (clamped == 0) ? "OFF" : (clamped < 100 ? "DIMMED" : "ON");
        repository.updateBrightnessAndStatus(id, clamped, status);
    }

    /**
     * Deletes a streetlight installation record from MySQL.
     */
    public boolean deleteStreetLight(Long id) {
        return repository.deleteById(id);
    }

    /**
     * Returns the SharedStreetLightFactory instance.
     */
    public SharedStreetLightFactory getFactory() {
        return factory;
    }

    private StreetLight mapEntityToModel(StreetLightEntity entity, SharedStreetLightProperties props) {
        return new StreetLight(
                entity.getId(),
                entity.getPoleCode(),
                entity.getLatitude(),
                entity.getLongitude(),
                entity.getCurrentBrightness(),
                entity.getStatus(),
                props
        );
    }

    /**
     * Result record encapsulating telemetry and memory benchmarks from a mass simulation run.
     */
    public record SimulationSummary(
            int simulatedLightsCount,
            String requestedModelKey,
            String modelType,
            int unitWattage,
            String ledManufacturer,
            String firmwareVersion,
            long sharedReferenceCount,
            int distinctIntrinsicInstances,
            double totalPowerWatts,
            double totalPowerKilowatts,
            long estimatedUnoptimizedBytes,
            long estimatedOptimizedBytes,
            double memorySavingsPercentage,
            long executionTimeMs
    ) implements Serializable {}
}
