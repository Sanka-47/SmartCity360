-- =============================================================================
-- SmartCity360 Database Migration
-- Version: V5
-- Description: City Policy Rules DSL Table and Initial Seeds (Interpreter Pattern)
-- Target RDBMS: MySQL 8.x / 9.x
-- =============================================================================

CREATE TABLE IF NOT EXISTS policy_rules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rule_name VARCHAR(100) NOT NULL UNIQUE,
    rule_expression TEXT NOT NULL,
    description VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_pr_name (rule_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- Seed Sample Municipal Policy Rules (DSL format):
-- Expressions are composed of terminal comparison expressions and non-terminal
-- logical conjunctions (AND, OR).
-- -----------------------------------------------------------------------------

INSERT INTO policy_rules (rule_name, rule_expression, description)
VALUES 
    (
        'NOISE_QUIET_HOURS',
        'noise_level > 70 AND hour >= 22',
        'Trigger municipal alert for noise pollution in residential zones during quiet night hours'
    ),
    (
        'PEAK_ENERGY_LOAD',
        'grid_load > 85 OR ambient_temp > 38',
        'Mandate automated power reduction or streetlight dimming when electrical grid load is critical'
    ),
    (
        'AIR_QUALITY_ALERT',
        'aqi > 150 AND wind_speed < 10',
        'Enforce low-emission vehicle restrictions during severe stagnant smog'
    ),
    (
        'DAYTIME_PARKING_CONGESTION',
        'parking_hour <= 18 AND zone_occupancy > 90',
        'Activate dynamic congestion pricing when downtown district parking occupancy exceeds 90%'
    ),
    (
        'SCHOOL_ZONE_SAFETY',
        'speed > 25 AND school_hours == 1',
        'Detect speed limit violation in active school zone'
    )
ON DUPLICATE KEY UPDATE rule_expression = VALUES(rule_expression);

-- Record Flyway migration step
INSERT INTO audit_logs (action, principal_name, entity_type, entity_id, status, details)
VALUES ('MIGRATION_V5', 'FLYWAY_MIGRATION', 'POLICY_RULES', 'V5', 'SUCCESS', 'Initialized policy_rules schema and DSL Interpreter pattern seeds.');
