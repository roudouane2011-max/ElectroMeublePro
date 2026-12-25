-- ============================================================
-- V17__installment_rates_and_ccp_workflow.sql
-- Configurable Installment Rates, CCP Payments & Verification Workflow
-- ============================================================

-- 1. Allow standalone installment contracts without a mandatory pre-existing cash sale
ALTER TABLE installment_plans
    ALTER COLUMN sale_id DROP NOT NULL;

-- 2. Expand installments status check to include PENDING_DUE and PENDING_VERIFICATION
ALTER TABLE installments
    DROP CONSTRAINT IF EXISTS chk_installment_status;

ALTER TABLE installments
    ADD CONSTRAINT chk_installment_status
        CHECK (status IN ('PENDING_DUE', 'DUE', 'PARTIAL', 'PAID', 'OVERDUE', 'PENDING_VERIFICATION', 'CANCELLED'));

-- 3. Add CCP transfer fields and verification lifecycle to installment_payments
ALTER TABLE installment_payments
    ADD COLUMN IF NOT EXISTS transfer_reference VARCHAR(100),
    ADD COLUMN IF NOT EXISTS transfer_date      DATE,
    ADD COLUMN IF NOT EXISTS slip_path          VARCHAR(500),
    ADD COLUMN IF NOT EXISTS verification_status VARCHAR(30) NOT NULL DEFAULT 'VERIFIED',
    ADD COLUMN IF NOT EXISTS verified_by        UUID REFERENCES users(id),
    ADD COLUMN IF NOT EXISTS verified_at        TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS rejection_reason   TEXT;

ALTER TABLE installment_payments
    DROP CONSTRAINT IF EXISTS chk_verification_status;

ALTER TABLE installment_payments
    ADD CONSTRAINT chk_verification_status
        CHECK (verification_status IN ('PENDING_VERIFICATION', 'VERIFIED', 'REJECTED'));

CREATE INDEX IF NOT EXISTS idx_inst_payments_verification
    ON installment_payments(verification_status, payment_date DESC);

CREATE INDEX IF NOT EXISTS idx_inst_payments_reference
    ON installment_payments(transfer_reference)
    WHERE transfer_reference IS NOT NULL;

-- 4. Credit Contracts: attributed seller and rate snapshots
ALTER TABLE credit_contracts
    ADD COLUMN IF NOT EXISTS seller_id             UUID REFERENCES users(id),
    ADD COLUMN IF NOT EXISTS applied_rate_pct      NUMERIC(5,2),
    ADD COLUMN IF NOT EXISTS rate_duration_months  INTEGER;

CREATE INDEX IF NOT EXISTS idx_credit_contracts_seller
    ON credit_contracts(store_id, seller_id, created_at DESC)
    WHERE seller_id IS NOT NULL;

-- 5. Credit Settings: duration-specific rates & CCP account info
ALTER TABLE credit_settings
    ADD COLUMN IF NOT EXISTS rate_3m                   NUMERIC(5,2) NOT NULL DEFAULT 5.00,
    ADD COLUMN IF NOT EXISTS rate_6m                   NUMERIC(5,2) NOT NULL DEFAULT 8.00,
    ADD COLUMN IF NOT EXISTS rate_12m                  NUMERIC(5,2) NOT NULL DEFAULT 15.00,
    ADD COLUMN IF NOT EXISTS rate_24m                  NUMERIC(5,2) NOT NULL DEFAULT 25.00,
    ADD COLUMN IF NOT EXISTS calculation_rule          VARCHAR(30)  NOT NULL DEFAULT 'PROGRESSIVE',
    ADD COLUMN IF NOT EXISTS reminder_days_before_due  INTEGER      NOT NULL DEFAULT 3,
    ADD COLUMN IF NOT EXISTS ccp_account_number        VARCHAR(50),
    ADD COLUMN IF NOT EXISTS ccp_key                   VARCHAR(10),
    ADD COLUMN IF NOT EXISTS ccp_account_holder        VARCHAR(150),
    ADD COLUMN IF NOT EXISTS ccp_rip                   VARCHAR(50);

-- 6. Insert new permissions for CCP verification and installment seller
INSERT INTO permissions (id, code, description, module) VALUES
    (gen_random_uuid(), 'CREDIT_VERIFY_CCP',    'التحقق من دفعات بريد الجزائر CCP واعتمادها', 'credit'),
    (gen_random_uuid(), 'CREDIT_RATE_SETTINGS', 'تعديل نسب التقسيط وإعدادات الائتمان',        'credit'),
    (gen_random_uuid(), 'FINANCIAL_VIEW',       'عرض الأرباح والتكاليف الحساسة',              'reports')
ON CONFLICT (code) DO NOTHING;

-- Grant new permissions to OWNER and MANAGER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'OWNER'
  AND p.code IN ('CREDIT_VERIFY_CCP', 'CREDIT_RATE_SETTINGS', 'FINANCIAL_VIEW')
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'MANAGER'
  AND p.code IN ('CREDIT_VERIFY_CCP')
ON CONFLICT DO NOTHING;

-- 7. Ensure INSTALLMENT_SELLER role exists for every store
INSERT INTO roles (id, store_id, name, description, system_role)
SELECT gen_random_uuid(), s.id, 'INSTALLMENT_SELLER', 'بائع التقسيط والائتمان المخصص', true
FROM stores s
WHERE NOT EXISTS (
    SELECT 1 FROM roles r WHERE r.store_id = s.id AND r.name = 'INSTALLMENT_SELLER'
);

-- Grant permissions to INSTALLMENT_SELLER role
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'INSTALLMENT_SELLER'
  AND p.code IN (
      'PRODUCT_VIEW', 'STOCK_VIEW',
      'CUSTOMER_VIEW', 'CUSTOMER_CREATE', 'CUSTOMER_UPDATE',
      'CREDIT_VIEW', 'CREDIT_CREATE',
      'INSTALLMENT_VIEW', 'INSTALLMENT_PAY',
      'SALE_CREATE', 'SALE_VIEW_OWN',
      'WARRANTY_VIEW'
  )
ON CONFLICT DO NOTHING;

-- 8. Ensure credit_settings row exists for each store
INSERT INTO credit_settings (
    store_id, installments_enabled, min_down_payment_pct, default_pricing_rule,
    default_increase_pct, default_grace_period_days, allow_partial_payments,
    allow_early_settlement, require_guarantor_above, require_id_document,
    require_income_proof, rate_3m, rate_6m, rate_12m, rate_24m,
    calculation_rule, reminder_days_before_due, updated_at
)
SELECT
    s.id, true, 20.00, 'PERCENTAGE_INCREASE',
    10.00, 3, true, true, 200000.00, true, false,
    5.00, 8.00, 15.00, 25.00, 'PROGRESSIVE', 3, NOW()
FROM stores s
ON CONFLICT (store_id) DO NOTHING;
