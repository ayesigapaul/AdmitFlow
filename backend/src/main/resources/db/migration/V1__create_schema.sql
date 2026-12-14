-- V1: application schema. Tenant core tables (institution, staff_account, ...) arrive in V2+ per the Database Design.
-- Flyway creates the "admitflow" schema itself (spring.flyway.create-schemas); this migration only records the baseline.
COMMENT ON SCHEMA admitflow IS 'AdmitFlow admissions and seat allotment';
