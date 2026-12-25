-- ============================================================
-- V13__mobile_companion_support.sql
-- Mobile Companion Pairing, Approvals, and Sync Enhancements
-- ============================================================

-- 1. Device Pairing Codes (Short expiry for QR setup)
CREATE TABLE IF NOT EXISTS device_pairing_codes (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id            UUID NOT NULL REFERENCES stores(id) ON DELETE CASCADE,
    pairing_code        VARCHAR(64) NOT NULL UNIQUE,
    server_url          VARCHAR(500) NOT NULL,
    created_by          UUID NOT NULL REFERENCES users(id),
    expires_at          TIMESTAMPTZ NOT NULL,
    used                BOOLEAN NOT NULL DEFAULT FALSE,
    used_by_device_id   VARCHAR(255),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_pairing_codes_lookup 
ON device_pairing_codes(pairing_code, used, expires_at);

-- 2. Enhanced Devices Metadata
ALTER TABLE devices ADD COLUMN IF NOT EXISTS is_revoked BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE devices ADD COLUMN IF NOT EXISTS revoked_at TIMESTAMPTZ;
ALTER TABLE devices ADD COLUMN IF NOT EXISTS model VARCHAR(100);
ALTER TABLE devices ADD COLUMN IF NOT EXISTS app_version VARCHAR(50);
ALTER TABLE devices ADD COLUMN IF NOT EXISTS device_fingerprint VARCHAR(255);

-- 3. Approvals Workflow (Discounts, Stock Adjustments, Price Changes)
CREATE TABLE IF NOT EXISTS approval_requests (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id            UUID NOT NULL REFERENCES stores(id) ON DELETE CASCADE,
    request_type        VARCHAR(50) NOT NULL, -- DISCOUNT, STOCK_ADJUSTMENT, PRICE_CHANGE, CREDIT_OVERRIDE
    status              VARCHAR(20) NOT NULL DEFAULT 'PENDING', -- PENDING, APPROVED, REJECTED
    requested_by        UUID NOT NULL REFERENCES users(id),
    approved_by         UUID REFERENCES users(id),
    reference_id        UUID,
    amount              NUMERIC(19,4),
    details             TEXT,
    idempotency_key     VARCHAR(100) UNIQUE,
    rejection_reason    TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    decided_at          TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_approvals_store_status 
ON approval_requests(store_id, status, created_at DESC);

-- 4. Sync Tracking (updated_at & deleted_at for incremental sync)
ALTER TABLE customers ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();
ALTER TABLE sales ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();
ALTER TABLE installments ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();
ALTER TABLE installments ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ;
ALTER TABLE installment_payments ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();
ALTER TABLE installment_payments ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ;
