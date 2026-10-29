package com.smartcity360.streetlights;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Feature D: Flyweight Factory
 * Thread-safe factory managing a pool of shared SharedStreetLightProperties instances.
 * Managed as a CDI ApplicationScoped bean so that across all user requests and concurrent threads,
 * the entire city infrastructure shares the exact same intrinsic property objects in memory.
 */
@ApplicationScoped
public class SharedStreetLightFactory {

    private static final Logger LOGGER = Logger.getLogger(SharedStreetLightFactory.class.getName());

    private final ConcurrentHashMap<String, SharedStreetLightProperties> flyweightPool = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        // Pre-populate canonical city streetlight hardware models
        registerProperties("URBAN-LED-PRO-100", new SharedStreetLightProperties(
                "URBAN-LED-PRO-100", 100, "Philips Lumileds", "v3.4.1", 12000, 4000
        ));
        registerProperties("SOLAR-ECO-60", new SharedStreetLightProperties(
                "SOLAR-ECO-60", 60, "Osram Opto", "v2.1.0", 7200, 3000
        ));
        registerProperties("HIGHWAY-LUMEN-250", new SharedStreetLightProperties(
                "HIGHWAY-LUMEN-250", 250, "Cree Lighting", "v4.0.0", 35000, 5000
        ));
        registerProperties("PARK-AMBIENT-40", new SharedStreetLightProperties(
                "PARK-AMBIENT-40", 40, "Nichia Corporation", "v1.8.0", 4800, 2700
        ));

        LOGGER.info(() -> "SharedStreetLightFactory initialized with " + flyweightPool.size() + " pre-cached hardware models.");
    }

    /**
     * Retrieves an existing shared property flyweight by model key.
     * If not present, creates a default profile on demand in a thread-safe manner.
     *
     * @param modelKey The unique hardware model code (e.g., "URBAN-LED-PRO-100")
     * @return The shared, immutable SharedStreetLightProperties flyweight instance
     */
    public SharedStreetLightProperties getProperties(String modelKey) {
        if (modelKey == null || modelKey.isBlank()) {
            modelKey = "URBAN-LED-PRO-100";
        }
        final String resolvedKey = modelKey.trim().toUpperCase();
        return flyweightPool.computeIfAbsent(resolvedKey, key -> {
            LOGGER.info(() -> "Creating on-demand flyweight profile for new model: " + key);
            return new SharedStreetLightProperties(key, 120, "Generic Municipal Standard", "v1.0.0", 11000, 4000);
        });
    }

    /**
     * Explicitly registers a custom streetlight hardware specification into the flyweight cache.
     *
     * @param modelKey Unique key for the hardware profile
     * @param properties Immutable intrinsic properties
     */
    public void registerProperties(String modelKey, SharedStreetLightProperties properties) {
        if (modelKey != null && properties != null) {
            flyweightPool.put(modelKey.trim().toUpperCase(), properties);
        }
    }

    /**
     * Checks if a model profile is already registered in the factory.
     */
    public boolean containsModel(String modelKey) {
        return modelKey != null && flyweightPool.containsKey(modelKey.trim().toUpperCase());
    }

    /**
     * Returns the total count of distinct intrinsic hardware profiles currently held in memory.
     */
    public int getCachedModelsCount() {
        return flyweightPool.size();
    }

    /**
     * Returns an unmodifiable view of all registered intrinsic models.
     */
    public Map<String, SharedStreetLightProperties> getAllCachedModels() {
        return Collections.unmodifiableMap(flyweightPool);
    }

    /**
     * Clears all cached models. Useful during testing or re-initialization.
     */
    public void clearCache() {
        flyweightPool.clear();
    }

    /**
     * Computes estimated memory comparison between standard object duplication
     * and the flyweight pattern for a given quantity of streetlights.
     *
     * @param totalLights Number of streetlight instances in the fleet
     * @return MemorySavingsDto containing bytes used and percentage saved
     */
    public MemorySavingsDto estimateMemorySavings(int totalLights) {
        // Estimated shallow memory footprint per SharedStreetLightProperties instance: ~128 bytes
        final long BYTES_PER_INTRINSIC_OBJECT = 128L;
        // Reference pointer size: 8 bytes (64-bit JVM)
        final long BYTES_PER_REFERENCE = 8L;

        long unoptimizedBytes = totalLights * BYTES_PER_INTRINSIC_OBJECT;
        long optimizedBytes = (flyweightPool.size() * BYTES_PER_INTRINSIC_OBJECT) + (totalLights * BYTES_PER_REFERENCE);
        double percentageSaved = unoptimizedBytes > 0 
                ? ((double) (unoptimizedBytes - optimizedBytes) / unoptimizedBytes) * 100.0 
                : 0.0;

        return new MemorySavingsDto(totalLights, flyweightPool.size(), unoptimizedBytes, optimizedBytes, percentageSaved);
    }

    public record MemorySavingsDto(
            int totalLights,
            int distinctFlyweightProfiles,
            long estimatedUnoptimizedBytes,
            long estimatedOptimizedBytes,
            double percentageSaved
    ) {}
}
