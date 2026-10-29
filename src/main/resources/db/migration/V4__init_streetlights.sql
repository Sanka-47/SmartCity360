-- =============================================================================
-- SmartCity360 Database Migration
-- Version: V4
-- Description: Efficient Management of Smart Street Lights (Flyweight Pattern)
-- Target RDBMS: MySQL 8.x / 9.x
-- =============================================================================

CREATE TABLE IF NOT EXISTS smart_streetlights (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pole_code VARCHAR(50) NOT NULL UNIQUE,
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL,
    current_brightness INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'OFF',
    model_key VARCHAR(50) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_ssl_model (model_key),
    INDEX idx_ssl_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- Seed Sample Streetlight Extrinsic State Records:
-- Shared model types referenced:
--  - 'URBAN-LED-PRO-100' (100W, Philips Lumileds, v3.4.1)
--  - 'SOLAR-ECO-60'      (60W, Osram Opto, v2.1.0)
--  - 'HIGHWAY-LUMEN-250' (250W, Cree Lighting, v4.0.0)
-- -----------------------------------------------------------------------------

INSERT INTO smart_streetlights (pole_code, latitude, longitude, current_brightness, status, model_key)
VALUES 
    ('POLE-DOWNTOWN-001', 40.712776, -74.005974, 80, 'ON', 'URBAN-LED-PRO-100'),
    ('POLE-DOWNTOWN-002', 40.713100, -74.006200, 80, 'ON', 'URBAN-LED-PRO-100'),
    ('POLE-DOWNTOWN-003', 40.713450, -74.006500, 60, 'DIMMED', 'URBAN-LED-PRO-100'),
    ('POLE-PARK-001',     40.718000, -74.002000, 100, 'ON', 'SOLAR-ECO-60'),
    ('POLE-PARK-002',     40.718500, -74.002500, 0, 'OFF', 'SOLAR-ECO-60'),
    ('POLE-HIGHWAY-001',  40.730000, -73.990000, 90, 'ON', 'HIGHWAY-LUMEN-250'),
    ('POLE-HIGHWAY-002',  40.730500, -73.990500, 90, 'ON', 'HIGHWAY-LUMEN-250'),
    ('POLE-HIGHWAY-003',  40.731000, -73.991000, 0, 'FAULT', 'HIGHWAY-LUMEN-250')
ON DUPLICATE KEY UPDATE id=id;

-- Record Flyway migration step
INSERT INTO audit_logs (action, principal_name, entity_type, entity_id, status, details)
VALUES ('MIGRATION_V4', 'FLYWAY_MIGRATION', 'SMART_STREETLIGHTS', 'V4', 'SUCCESS', 'Initialized smart_streetlights schema and Flyweight pattern seeds.');
