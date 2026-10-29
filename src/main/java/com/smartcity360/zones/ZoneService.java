package com.smartcity360.zones;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Service Layer for Feature B: Smart Zones (Composite Pattern).
 * Manages conversion between relational JPA ZoneEntity records and the in-memory
 * CityComponent composite tree hierarchy, executing recursive operations.
 */
@ApplicationScoped
public class ZoneService {

    private static final Logger LOGGER = Logger.getLogger(ZoneService.class.getName());

    @Inject
    private ZoneRepository repository;

    public ZoneService() {
    }

    public ZoneService(ZoneRepository repository) {
        this.repository = repository;
    }

    /**
     * Builds and returns the complete composite tree graph starting from the root city node.
     */
    public CityComponent buildFullCompositeTree() {
        List<ZoneEntity> allEntities = repository.findAll();
        if (allEntities.isEmpty()) {
            return new CompositeZone(0L, "Empty City Grid", ZoneType.CITY, false);
        }

        // Map children by parent ID for fast recursive assembly
        Map<Long, List<ZoneEntity>> childrenMap = allEntities.stream()
                .filter(e -> e.getParent() != null && e.getParent().getId() != null)
                .collect(Collectors.groupingBy(e -> e.getParent().getId()));

        // Identify root nodes (nodes without a parent)
        List<ZoneEntity> rootEntities = allEntities.stream()
                .filter(e -> e.getParent() == null)
                .toList();

        if (rootEntities.isEmpty()) {
            // Fallback if circular or corrupted: use the first node as root
            return assembleCompositeNode(allEntities.getFirst(), childrenMap);
        }

        if (rootEntities.size() == 1) {
            return assembleCompositeNode(rootEntities.getFirst(), childrenMap);
        }

        // If multiple roots exist, group under a unified City root container
        CompositeZone superRoot = new CompositeZone(0L, "Municipal Urban Center", ZoneType.CITY, true);
        for (ZoneEntity rootEntity : rootEntities) {
            superRoot.add(assembleCompositeNode(rootEntity, childrenMap));
        }
        return superRoot;
    }

    /**
     * Builds a composite tree graph rooted at the specified zone ID.
     */
    public CityComponent buildCompositeTreeById(Long rootId) {
        List<ZoneEntity> allEntities = repository.findAll();
        Map<Long, List<ZoneEntity>> childrenMap = allEntities.stream()
                .filter(e -> e.getParent() != null && e.getParent().getId() != null)
                .collect(Collectors.groupingBy(e -> e.getParent().getId()));

        ZoneEntity targetRoot = allEntities.stream()
                .filter(e -> Objects.equals(e.getId(), rootId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Zone not found with ID: " + rootId));

        return assembleCompositeNode(targetRoot, childrenMap);
    }

    /**
     * Recursive helper assembling CompositeZone and Building components.
     */
    private CityComponent assembleCompositeNode(ZoneEntity entity, Map<Long, List<ZoneEntity>> childrenMap) {
        if (entity.getZoneType() == ZoneType.BUILDING) {
            return new Building(
                    entity.getId(),
                    entity.getName(),
                    entity.getEnergyUsage(),
                    entity.isPowerActive()
            );
        }

        CompositeZone container = new CompositeZone(
                entity.getId(),
                entity.getName(),
                entity.getZoneType(),
                entity.isPowerActive()
        );

        List<ZoneEntity> children = childrenMap.getOrDefault(entity.getId(), Collections.emptyList());
        for (ZoneEntity childEntity : children) {
            container.add(assembleCompositeNode(childEntity, childrenMap));
        }

        return container;
    }

    /**
     * Calculates total aggregate energy consumption (kWh) of a zone tree.
     */
    public double reportTotalUsage(Long zoneId) {
        CityComponent tree = (zoneId != null) ? buildCompositeTreeById(zoneId) : buildFullCompositeTree();
        return tree.reportUsage();
    }

    /**
     * Recursively shuts down power across the specified zone and all of its descendants,
     * updating both the in-memory Composite graph and persisting the state to MySQL.
     */
    @Transactional
    public void shutdownZonePower(Long zoneId) {
        if (zoneId == null) {
            throw new IllegalArgumentException("Zone ID cannot be null for power shutdown");
        }

        LOGGER.log(Level.INFO, "Executing emergency recursive power shutdown for Zone ID: {0}", zoneId);

        // 1. Execute in-memory composite shutdown
        CityComponent tree = buildCompositeTreeById(zoneId);
        tree.shutdownPower();

        // 2. Recursively persist powerActive=false down the database hierarchy
        shutdownDatabaseBranch(zoneId);

        LOGGER.log(Level.INFO, "Recursive power shutdown successfully applied to Zone ID {0} and all descendants.", zoneId);
    }

    @Transactional
    public void restoreZonePower(Long zoneId) {
        if (zoneId == null) {
            throw new IllegalArgumentException("Zone ID cannot be null for power restore");
        }
        LOGGER.log(Level.INFO, "Restoring power for Zone ID: {0}", zoneId);
        restoreDatabaseBranch(zoneId);
    }

    private void shutdownDatabaseBranch(Long zoneId) {
        repository.updatePowerStatus(zoneId, false);
        List<ZoneEntity> children = repository.findByParentId(zoneId);
        for (ZoneEntity child : children) {
            shutdownDatabaseBranch(child.getId());
        }
    }

    private void restoreDatabaseBranch(Long zoneId) {
        repository.updatePowerStatus(zoneId, true);
        List<ZoneEntity> children = repository.findByParentId(zoneId);
        for (ZoneEntity child : children) {
            restoreDatabaseBranch(child.getId());
        }
    }

    @Transactional
    public ZoneEntity createZone(String name, ZoneType zoneType, Long parentId, double energyUsage) {
        ZoneEntity parent = null;
        if (parentId != null) {
            parent = repository.findById(parentId)
                    .orElseThrow(() -> new IllegalArgumentException("Parent zone not found with ID: " + parentId));
        }

        ZoneEntity entity = new ZoneEntity(name, zoneType, parent, energyUsage);
        return repository.save(entity);
    }

    public List<ZoneEntity> getAllZones() {
        return repository.findAll();
    }

    public List<ZoneEntity> getRootZones() {
        return repository.findRootZones();
    }

    public Optional<ZoneEntity> getZoneById(Long id) {
        return repository.findById(id);
    }
}
