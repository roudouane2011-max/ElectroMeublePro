-- ============================================================
-- V8__multi_branch_organizations.sql
-- Multi-branch support: Organizations + branch switching
-- ============================================================

-- 1) Organizations table
CREATE TABLE IF NOT EXISTS organizations (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    name            VARCHAR(200) NOT NULL,
    owner_user_id   UUID        REFERENCES users(id),
    phone           VARCHAR(50),
    email           VARCHAR(255),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2) Add organization_id to stores
ALTER TABLE stores
    ADD COLUMN IF NOT EXISTS organization_id UUID REFERENCES organizations(id),
    ADD COLUMN IF NOT EXISTS is_main_branch BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS branch_code   VARCHAR(50);

CREATE INDEX IF NOT EXISTS idx_stores_org ON stores(organization_id);

-- 3) Add organization_id + active_store_id to users
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS organization_id UUID REFERENCES organizations(id),
    ADD COLUMN IF NOT EXISTS active_store_id UUID REFERENCES stores(id);

CREATE INDEX IF NOT EXISTS idx_users_org ON users(organization_id);
CREATE INDEX IF NOT EXISTS idx_users_active_store ON users(active_store_id);

-- 4) Backfill: create one organization for existing store
DO $$
DECLARE
    v_org_id UUID;
    v_store_id UUID;
    v_owner_id UUID;
    v_store_name VARCHAR(200);
BEGIN
    -- Skip if already done
    IF (SELECT COUNT(*) FROM organizations) > 0 THEN
        RETURN;
    END IF;

    -- Get the (first) store and its admin
    SELECT id, name INTO v_store_id, v_store_name
    FROM stores ORDER BY created_at LIMIT 1;

    IF v_store_id IS NULL THEN
        RETURN;
    END IF;

    SELECT id INTO v_owner_id FROM users
    WHERE store_id = v_store_id AND deleted_at IS NULL
    ORDER BY created_at LIMIT 1;

    -- Create organization
    INSERT INTO organizations (name, owner_user_id)
    VALUES (COALESCE(v_store_name, 'مؤسستي'), v_owner_id)
    RETURNING id INTO v_org_id;

    -- Link store
    UPDATE stores
    SET organization_id = v_org_id,
        is_main_branch = TRUE,
        branch_code = 'MAIN'
    WHERE id = v_store_id;

    -- Link all users of this store
    UPDATE users
    SET organization_id = v_org_id
    WHERE store_id = v_store_id AND organization_id IS NULL;
END $$;