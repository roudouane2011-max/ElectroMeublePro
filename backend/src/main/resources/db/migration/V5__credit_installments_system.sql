-- ============================================================
-- V5__credit_installments_system.sql
-- Production-Ready Customer, Credit & Installment System
-- ============================================================

-- 1. Extend Customers table with types, demographic & identity information
ALTER TABLE customers
    ADD customer_type            VARCHAR(30) NOT NULL DEFAULT 'CLIENT_COMPTANT',
    ADD wilaya                   VARCHAR(100),
    ADD municipality             VARCHAR(100),
    ADD first_name               VARCHAR(100),
    ADD last_name                VARCHAR(100),
    ADD email                    VARCHAR(255),
    ADD date_of_birth            DATE,
    ADD id_document_type         VARCHAR(50),
    ADD id_document_number       VARCHAR(100),
    ADD id_document_expiry       DATE,
    ADD id_document_front_path   VARCHAR(500),
    ADD id_document_back_path    VARCHAR(500),
    ADD profession               VARCHAR(150),
    ADD employer                 VARCHAR(150),
    ADD employer_phone           VARCHAR(50),
    ADD monthly_income           NUMERIC(19,4);

ALTER TABLE customers
    DROP CONSTRAINT IF EXISTS chk_customer_type;

ALTER TABLE customers
    ADD CONSTRAINT chk_customer_type
        CHECK (customer_type IN ('CLIENT_COMPTANT', 'CLIENT_CREDIT', 'CLIENT_FACILITES'));

CREATE INDEX IF NOT EXISTS idx_customers_type ON customers(store_id, customer_type) WHERE deleted_at IS NULL;
CREATE INDEX IF NOT EXISTS idx_customers_phone ON customers(store_id, phone1) WHERE deleted_at IS NULL;

-- 2. Credit Contract Number Sequence
CREATE SEQUENCE IF NOT EXISTS credit_contract_seq START WITH 1 INCREMENT BY 1 NO CYCLE;

-- 3. Credit Contracts Table
CREATE TABLE IF NOT EXISTS credit_contracts (
    id                          UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id                    UUID            NOT NULL REFERENCES stores(id),
    customer_id                 UUID            NOT NULL REFERENCES customers(id),
    sale_id                     UUID            REFERENCES sales(id),
    contract_number             VARCHAR(50)     NOT NULL UNIQUE,
    status                      VARCHAR(30)     NOT NULL DEFAULT 'ACTIVE',
    cash_price                  NUMERIC(19,4)   NOT NULL,
    pricing_rule                VARCHAR(30)     NOT NULL DEFAULT 'PERCENTAGE_INCREASE',
    increase_amount             NUMERIC(19,4)   NOT NULL DEFAULT 0,
    installment_price           NUMERIC(19,4)   NOT NULL,
    down_payment                NUMERIC(19,4)   NOT NULL DEFAULT 0,
    financed_amount             NUMERIC(19,4)   NOT NULL,
    num_installments            INTEGER         NOT NULL,
    frequency                   VARCHAR(20)     NOT NULL DEFAULT 'MONTHLY',
    first_due_date              DATE            NOT NULL,
    installment_amount          NUMERIC(19,4)   NOT NULL,
    remaining_balance           NUMERIC(19,4)   NOT NULL,
    credit_file_completion_pct  INTEGER         NOT NULL DEFAULT 100,
    grace_period_days           INTEGER         NOT NULL DEFAULT 3,
    approved_by                 UUID            REFERENCES users(id),
    approved_at                 TIMESTAMPTZ,
    override_reason             TEXT,
    terms_and_conditions        TEXT,
    notes                       TEXT,
    created_by                  UUID            REFERENCES users(id),
    created_at                  TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at                  TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_contract_status CHECK (status IN (
        'DRAFT', 'PENDING_APPROVAL', 'ACTIVE', 'PARTIALLY_PAID', 'OVERDUE', 'SETTLED_EARLY', 'COMPLETED', 'CANCELLED'
    )),
    CONSTRAINT chk_contract_pricing_rule CHECK (pricing_rule IN (
        'NO_INCREASE', 'FIXED_INCREASE', 'PERCENTAGE_INCREASE'
    )),
    CONSTRAINT chk_contract_frequency CHECK (frequency IN (
        'WEEKLY', 'BIWEEKLY', 'MONTHLY', 'CUSTOM'
    )),
    CONSTRAINT chk_contract_installments CHECK (num_installments > 0),
    CONSTRAINT chk_contract_financed CHECK (financed_amount >= 0)
);

CREATE INDEX IF NOT EXISTS idx_credit_contracts_customer ON credit_contracts(customer_id, status);
CREATE INDEX IF NOT EXISTS idx_credit_contracts_store ON credit_contracts(store_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_credit_contracts_sale ON credit_contracts(sale_id);

-- 4. Credit Contract Line Items (Multiple products per contract)
CREATE TABLE IF NOT EXISTS credit_contract_items (
    id                  UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    contract_id         UUID            NOT NULL REFERENCES credit_contracts(id) ON DELETE CASCADE,
    product_id          UUID            NOT NULL REFERENCES products(id),
    quantity            INTEGER         NOT NULL DEFAULT 1,
    unit_price          NUMERIC(19,4)   NOT NULL,
    total_price         NUMERIC(19,4)   NOT NULL,
    notes               VARCHAR(255),
    CONSTRAINT chk_contract_item_qty CHECK (quantity > 0)
);

CREATE INDEX IF NOT EXISTS idx_contract_items_contract ON credit_contract_items(contract_id);
CREATE INDEX IF NOT EXISTS idx_contract_items_product ON credit_contract_items(product_id);

-- 5. Credit Guarantors Table
CREATE TABLE IF NOT EXISTS credit_guarantors (
    id                  UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    contract_id         UUID            NOT NULL REFERENCES credit_contracts(id) ON DELETE CASCADE,
    name                VARCHAR(200)    NOT NULL,
    phone               VARCHAR(50),
    address             TEXT,
    id_document_type    VARCHAR(50),
    id_document_number  VARCHAR(100),
    relationship        VARCHAR(100),
    employer            VARCHAR(150),
    monthly_income      NUMERIC(19,4),
    notes               TEXT,
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_guarantors_contract ON credit_guarantors(contract_id);

-- 6. Customer Documents Table
CREATE TABLE IF NOT EXISTS customer_documents (
    id                  UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id         UUID            NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    contract_id         UUID            REFERENCES credit_contracts(id) ON DELETE SET NULL,
    document_type       VARCHAR(50)     NOT NULL,
    file_name           VARCHAR(255)    NOT NULL,
    file_path           VARCHAR(500)    NOT NULL,
    file_size_bytes     BIGINT,
    status              VARCHAR(30)     NOT NULL DEFAULT 'VERIFIED',
    notes               TEXT,
    uploaded_by         UUID            REFERENCES users(id),
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_doc_type CHECK (document_type IN (
        'IDENTITY', 'INCOME_PROOF', 'GUARANTOR_ID', 'SIGNED_CONTRACT', 'PAYMENT_PROOF', 'OTHER'
    )),
    CONSTRAINT chk_doc_status CHECK (status IN ('PENDING', 'VERIFIED', 'REJECTED'))
);

CREATE INDEX IF NOT EXISTS idx_customer_docs_customer ON customer_documents(customer_id);
CREATE INDEX IF NOT EXISTS idx_customer_docs_contract ON customer_documents(contract_id);

-- 7. Credit Audit Logs Table (Immutable Audit History)
CREATE TABLE IF NOT EXISTS credit_audit_logs (
    id                  UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id            UUID            NOT NULL REFERENCES stores(id),
    user_id             UUID            REFERENCES users(id),
    action              VARCHAR(50)     NOT NULL,
    entity_type         VARCHAR(50)     NOT NULL,
    entity_id           UUID            NOT NULL,
    previous_value      TEXT,
    new_value           TEXT,
    reason              TEXT,
    ip_address          VARCHAR(50),
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_credit_audit_store ON credit_audit_logs(store_id, action, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_credit_audit_entity ON credit_audit_logs(entity_type, entity_id);

-- 8. Credit Settings Table
CREATE TABLE IF NOT EXISTS credit_settings (
    store_id                    UUID            PRIMARY KEY REFERENCES stores(id) ON DELETE CASCADE,
    installments_enabled        BOOLEAN         NOT NULL DEFAULT TRUE,
    min_down_payment_pct        NUMERIC(5,2)    NOT NULL DEFAULT 20.00,
    default_pricing_rule        VARCHAR(30)     NOT NULL DEFAULT 'PERCENTAGE_INCREASE',
    default_increase_pct        NUMERIC(5,2)    NOT NULL DEFAULT 10.00,
    default_grace_period_days   INTEGER         NOT NULL DEFAULT 3,
    allow_partial_payments      BOOLEAN         NOT NULL DEFAULT TRUE,
    allow_early_settlement      BOOLEAN         NOT NULL DEFAULT TRUE,
    require_guarantor_above     NUMERIC(19,4)   NOT NULL DEFAULT 200000.00,
    require_id_document         BOOLEAN         NOT NULL DEFAULT TRUE,
    require_income_proof        BOOLEAN         NOT NULL DEFAULT FALSE,
    updated_at                  TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

-- 9. Insert Credit Permissions if not exists
INSERT INTO permissions (id, code, description, module) VALUES
    (gen_random_uuid(), 'CREDIT_VIEW',           'عرض عقود الائتمان والتقسيط',       'credit'),
    (gen_random_uuid(), 'CREDIT_CREATE',         'إنشاء عقود تقسيط جديدة',           'credit'),
    (gen_random_uuid(), 'CREDIT_APPROVE',        'الموافقة على عقود التقسيط',        'credit'),
    (gen_random_uuid(), 'CREDIT_OVERRIDE_LIMIT', 'تجاوز سقف الائتمان والملفات الناقصة','credit'),
    (gen_random_uuid(), 'CREDIT_CANCEL',         'إلغاء عقود التقسيط',               'credit'),
    (gen_random_uuid(), 'CREDIT_PAYMENT',        'تسجيل وإلغاء دفعات الأقساط',       'credit'),
    (gen_random_uuid(), 'CREDIT_SETTINGS',       'ضبط إعدادات التقسيط والفوائد',      'credit')
ON CONFLICT (code) DO NOTHING;

-- Grant permissions to existing roles
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'OWNER' AND p.module = 'credit'
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'MANAGER' AND p.code IN ('CREDIT_VIEW', 'CREDIT_CREATE', 'CREDIT_APPROVE', 'CREDIT_OVERRIDE_LIMIT', 'CREDIT_PAYMENT')
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'CASHIER' AND p.code IN ('CREDIT_VIEW', 'CREDIT_CREATE', 'CREDIT_PAYMENT')
ON CONFLICT DO NOTHING;
