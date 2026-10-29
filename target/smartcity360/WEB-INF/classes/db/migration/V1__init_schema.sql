-- =============================================================================
-- SmartCity360 Initial Database Migration
-- Version: V1
-- Description: Base schema for Smart Zones, Energy Readings, Complaints,
--              Streetlights, Audit Logs, Users, Policies, and Payments
-- Target RDBMS: MySQL 8.x / 9.x
-- =============================================================================

-- Disable foreign key checks during schema creation
SET FOREIGN_KEY_CHECKS = 0;

-- -----------------------------------------------------------------------------
-- 1. Table: users (Security & Authentication)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    full_name VARCHAR(100) NOT NULL,
    role VARCHAR(30) NOT NULL DEFAULT 'CITIZEN',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_users_username (username),
    INDEX idx_users_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 2. Table: zones (Feature B: Smart Zones)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS zones (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    zone_code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    area_sq_km DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    max_power_capacity_kwh DECIMAL(12, 2) NOT NULL DEFAULT 5000.00,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_zones_code (zone_code),
    INDEX idx_zones_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 3. Table: energy_readings (Feature A: Energy Meter Streams)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS energy_readings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    meter_id VARCHAR(50) NOT NULL,
    zone_id BIGINT NOT NULL,
    kwh_reading DECIMAL(10, 4) NOT NULL,
    voltage DECIMAL(6, 2) NOT NULL DEFAULT 230.00,
    current_amperes DECIMAL(6, 2) NOT NULL DEFAULT 0.00,
    power_factor DECIMAL(4, 2) NOT NULL DEFAULT 0.95,
    recorded_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_energy_zone FOREIGN KEY (zone_id) REFERENCES zones(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_energy_meter (meter_id),
    INDEX idx_energy_zone_recorded (zone_id, recorded_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 4. Table: complaints (Feature C: Citizen Complaints)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS complaints (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ticket_number VARCHAR(36) NOT NULL UNIQUE,
    citizen_name VARCHAR(100) NOT NULL,
    citizen_email VARCHAR(100) NOT NULL,
    category VARCHAR(50) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    zone_id BIGINT NULL,
    assigned_officer VARCHAR(100) NULL,
    resolution_notes TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_complaints_zone FOREIGN KEY (zone_id) REFERENCES zones(id) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX idx_complaints_ticket (ticket_number),
    INDEX idx_complaints_status (status),
    INDEX idx_complaints_priority (priority)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 5. Table: streetlights (Feature D: Street Light Simulator)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS streetlights (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pole_code VARCHAR(50) NOT NULL UNIQUE,
    zone_id BIGINT NOT NULL,
    brightness_level INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'OFF',
    power_watts DECIMAL(6, 2) NOT NULL DEFAULT 150.00,
    latitude DECIMAL(10, 7) NULL,
    longitude DECIMAL(10, 7) NULL,
    last_ping_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_streetlights_zone FOREIGN KEY (zone_id) REFERENCES zones(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_brightness CHECK (brightness_level >= 0 AND brightness_level <= 100),
    INDEX idx_streetlights_zone (zone_id),
    INDEX idx_streetlights_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 6. Table: city_policies (Feature E: City Policy Parser)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS city_policies (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    policy_code VARCHAR(50) NOT NULL UNIQUE,
    title VARCHAR(150) NOT NULL,
    policy_type VARCHAR(50) NOT NULL,
    dsl_expression TEXT NOT NULL,
    is_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_policies_code (policy_code),
    INDEX idx_policies_enabled (is_enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 7. Table: payments (Financial & Municipal Billing)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_ref VARCHAR(64) NOT NULL UNIQUE,
    payer_name VARCHAR(100) NOT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    payment_type VARCHAR(50) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_payments_ref (transaction_ref),
    INDEX idx_payments_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 8. Table: audit_logs (System & Security Audit Trail)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    action VARCHAR(50) NOT NULL,
    principal_name VARCHAR(100) NOT NULL DEFAULT 'SYSTEM',
    entity_type VARCHAR(50) NOT NULL,
    entity_id VARCHAR(50) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SUCCESS',
    details TEXT NULL,
    ip_address VARCHAR(45) NULL,
    timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_audit_action (action),
    INDEX idx_audit_timestamp (timestamp)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Re-enable foreign key checks
SET FOREIGN_KEY_CHECKS = 1;

-- -----------------------------------------------------------------------------
-- Seed Initial Data
-- -----------------------------------------------------------------------------
-- Default Administrative User (Password: admin123 - bcrypt hash placeholder)
INSERT INTO users (username, password_hash, email, full_name, role, is_active)
VALUES ('admin', '$2a$12$e8rO8sRvh3.jQv3G91Qx1OSFk8gS5jV2VwF0/n6h5P4j1Y6j0g52W', 'admin@smartcity360.local', 'City System Administrator', 'ADMIN', TRUE)
ON DUPLICATE KEY UPDATE id=id;

-- Seed Base Smart Zones
INSERT INTO zones (zone_code, name, description, status, area_sq_km, max_power_capacity_kwh)
VALUES
    ('ZN-CENTRAL', 'Central Downtown Commercial', 'High-density commercial and business district', 'ACTIVE', 4.50, 15000.00),
    ('ZN-NORTH-IND', 'North Industrial Zone', 'Manufacturing plants and logistics facilities', 'ACTIVE', 12.30, 45000.00),
    ('ZN-SOUTH-RES', 'South Residential Park', 'Suburban green living and residential quarters', 'ACTIVE', 8.20, 12000.00)
ON DUPLICATE KEY UPDATE id=id;

-- Seed Sample Streetlights
INSERT INTO streetlights (pole_code, zone_id, brightness_level, status, power_watts, latitude, longitude)
VALUES
    ('SL-ZN1-001', 1, 80, 'ON', 120.00, 40.712776, -74.005974),
    ('SL-ZN1-002', 1, 80, 'ON', 120.00, 40.713100, -74.006200),
    ('SL-ZN2-001', 2, 40, 'DIMMED', 150.00, 40.730000, -73.990000)
ON DUPLICATE KEY UPDATE id=id;

-- Seed Sample City Policy
INSERT INTO city_policies (policy_code, title, policy_type, dsl_expression, is_enabled)
VALUES
    ('POL-PEAK-HOURS', 'Peak Energy Load Throttling', 'ENERGY_QUOTA', 'WHEN grid.load > 85% THEN dim_streetlights(50) AND alert_operators()', TRUE)
ON DUPLICATE KEY UPDATE id=id;

-- Record Schema Migration in Audit Log
INSERT INTO audit_logs (action, principal_name, entity_type, entity_id, status, details)
VALUES ('SCHEMA_INIT', 'FLYWAY_MIGRATION', 'DATABASE', 'V1', 'SUCCESS', 'Initial database schema and seed data created successfully.');
