-- ============================================================
-- V9__add_missing_store_columns.sql
-- Adds columns that the Store/User entities expect but V8 missed.
-- ============================================================

-- 1) stores.active
ALTER TABLE stores ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE;

-- 2) stores.updated_at (commonly used but sometimes forgotten)
ALTER TABLE stores ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

-- 3) users.deleted_at and deleted_by already exist in V1

-- 4) Add indexes for branch queries
CREATE INDEX IF NOT EXISTS idx_stores_active ON stores(active) WHERE active = TRUE;
CREATE INDEX IF NOT EXISTS idx_stores_branch_code ON stores(branch_code) WHERE branch_code IS NOT NULL;

-- 5) Sample branch data (optional, comment out if not wanted)
-- UPDATE stores SET branch_code = 'MAIN' WHERE branch_code IS NULL;