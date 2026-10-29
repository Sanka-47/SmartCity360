-- =============================================================================
-- SmartCity360 Database Migration
-- Version: V3
-- Description: Escalation of Citizen Complaints (Chain of Responsibility Pattern)
-- Target RDBMS: MySQL 8.x / 9.x
-- =============================================================================

CREATE TABLE IF NOT EXISTS citizen_complaint_escalations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    citizen_name VARCHAR(100) NOT NULL,
    description TEXT NOT NULL,
    severity_level VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL,
    current_handler VARCHAR(50) NOT NULL,
    resolution_notes TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_cce_severity (severity_level),
    INDEX idx_cce_status (status),
    INDEX idx_cce_handler (current_handler)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- Seed Sample Complaints processed via Chain of Responsibility:
-- 1. Low: Handled by Local Staff
-- 2. Medium: Handled by Department Supervisor
-- 3. High: Handled by City Manager
-- 4. Critical: Escalated by City Manager (Emergency Action)
-- -----------------------------------------------------------------------------

INSERT INTO citizen_complaint_escalations (citizen_name, description, severity_level, status, current_handler, resolution_notes)
VALUES 
    ('John Doe', 'Park bench requires repainting on Elm Street.', 'Low', 'RESOLVED', 'Local Staff', 'Resolved directly by Local Staff: standard municipal guidance provided.'),
    ('Alice Smith', 'Intermittent street light flickering across Sector 4.', 'Medium', 'RESOLVED', 'Supervisor', 'Resolved by Department Supervisor: dispatch order issued.'),
    ('Robert Johnson', 'Water pipe rupture causing flooding on Maple Avenue.', 'High', 'IN_PROGRESS', 'City Manager', 'Under review by City Manager: high-priority urban action committee formed.'),
    ('Elena Rostova', 'Substation electrical failure causing district-wide power outage.', 'Critical', 'ESCALATED', 'City Manager', 'CRITICAL ESCALATION: Emergency protocol activated by City Manager & Mayor\'s office.')
ON DUPLICATE KEY UPDATE id=id;

-- Record Flyway migration step
INSERT INTO audit_logs (action, principal_name, entity_type, entity_id, status, details)
VALUES ('MIGRATION_V3', 'FLYWAY_MIGRATION', 'COMPLAINTS_ESCALATION', 'V3', 'SUCCESS', 'Initialized citizen_complaint_escalations schema and Chain of Responsibility seeds.');
