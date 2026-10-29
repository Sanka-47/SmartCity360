-- =============================================================================
-- SmartCity360 Database Migration
-- Version: V2
-- Description: Hierarchical Structure of Smart Zones (Composite Pattern)
-- Target RDBMS: MySQL 8.x / 9.x
-- =============================================================================

CREATE TABLE IF NOT EXISTS hierarchical_zones (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    zone_type VARCHAR(20) NOT NULL,
    parent_id BIGINT NULL,
    energy_usage DOUBLE NOT NULL DEFAULT 0.0,
    power_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_hierarchical_zones_parent FOREIGN KEY (parent_id) 
        REFERENCES hierarchical_zones(id) ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX idx_hz_parent (parent_id),
    INDEX idx_hz_type (zone_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- Seed Sample Hierarchical Zone Graph:
-- Metropolis City (Root)
--  ├── Downtown Commercial District
--  │    ├── 5th Avenue Commercial
--  │    │    ├── Metropolis Tech Tower (450.5 kWh)
--  │    │    └── City Financial Center (620.0 kWh)
--  │    └── Broadway Boulevard
--  │         └── Grand Plaza Hotel (310.8 kWh)
--  └── North Industrial Park
--       └── Foundry Road
--            ├── Solar Power Substation A (1250.0 kWh)
--            └── Smart Logistics Hub (780.2 kWh)
-- -----------------------------------------------------------------------------

-- 1. Root: City
INSERT INTO hierarchical_zones (id, name, zone_type, parent_id, energy_usage, power_active)
VALUES (1, 'Metropolis City', 'CITY', NULL, 0.0, TRUE)
ON DUPLICATE KEY UPDATE name=VALUES(name);

-- 2. Districts (under Metropolis City)
INSERT INTO hierarchical_zones (id, name, zone_type, parent_id, energy_usage, power_active)
VALUES 
    (2, 'Downtown Commercial District', 'DISTRICT', 1, 0.0, TRUE),
    (3, 'North Industrial Park', 'DISTRICT', 1, 0.0, TRUE)
ON DUPLICATE KEY UPDATE name=VALUES(name);

-- 3. Streets (under Districts)
INSERT INTO hierarchical_zones (id, name, zone_type, parent_id, energy_usage, power_active)
VALUES 
    (4, '5th Avenue Commercial', 'STREET', 2, 0.0, TRUE),
    (5, 'Broadway Boulevard', 'STREET', 2, 0.0, TRUE),
    (6, 'Foundry Road', 'STREET', 3, 0.0, TRUE)
ON DUPLICATE KEY UPDATE name=VALUES(name);

-- 4. Buildings (Leaves with energy readings)
INSERT INTO hierarchical_zones (id, name, zone_type, parent_id, energy_usage, power_active)
VALUES 
    (7, 'Metropolis Tech Tower', 'BUILDING', 4, 450.50, TRUE),
    (8, 'City Financial Center', 'BUILDING', 4, 620.00, TRUE),
    (9, 'Grand Plaza Hotel', 'BUILDING', 5, 310.80, TRUE),
    (10, 'Solar Power Substation A', 'BUILDING', 6, 1250.00, TRUE),
    (11, 'Smart Logistics Hub', 'BUILDING', 6, 780.20, TRUE)
ON DUPLICATE KEY UPDATE name=VALUES(name), energy_usage=VALUES(energy_usage);

-- Audit log for migration
INSERT INTO audit_logs (action, principal_name, entity_type, entity_id, status, details)
VALUES ('MIGRATION_V2', 'FLYWAY_MIGRATION', 'HIERARCHICAL_ZONES', 'V2', 'SUCCESS', 'Initialized 4-tier Composite Zone hierarchy (City, Districts, Streets, Buildings).');
