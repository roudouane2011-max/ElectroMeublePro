-- ============================================================
-- V3__customers_suppliers_sales.sql
-- ============================================================

-- ============================================================
-- SUPPLIERS
-- ============================================================
CREATE TABLE suppliers (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id        UUID        NOT NULL REFERENCES stores(id),
    name            VARCHAR(200) NOT NULL,
    contact_name    VARCHAR(200),
    phone           VARCHAR(50),
    email           VARCHAR(255),
    address         TEXT,
    tax_id          VARCHAR(100),
    credit_balance  NUMERIC(19,4) NOT NULL DEFAULT 0,
    active          BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted_at      TIMESTAMPTZ,
    deleted_by      UUID        REFERENCES users(id)
);

CREATE INDEX idx_suppliers_store ON suppliers(store_id) WHERE deleted_at IS NULL;

CREATE TABLE supplier_transactions (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    supplier_id         UUID        NOT NULL REFERENCES suppliers(id),
    transaction_type    VARCHAR(30) NOT NULL,
    amount              NUMERIC(19,4) NOT NULL,
    reference           VARCHAR(200),
    reference_id        UUID,
    note                TEXT,
    created_by          UUID        REFERENCES users(id),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_supplier_tx_type CHECK (transaction_type IN (
        'INVOICE','PAYMENT','CREDIT_NOTE','RETURN','ADJUSTMENT'
    ))
);

CREATE INDEX idx_supplier_tx_supplier ON supplier_transactions(supplier_id, created_at DESC);

-- ============================================================
-- CUSTOMERS
-- ============================================================
CREATE TABLE customers (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id        UUID        NOT NULL REFERENCES stores(id),
    name            VARCHAR(200) NOT NULL,
    phone1          VARCHAR(50),
    phone2          VARCHAR(50),
    address         TEXT,
    city            VARCHAR(100),
    notes           TEXT,
    credit_limit    NUMERIC(19,4) NOT NULL DEFAULT 0,
    credit_balance  NUMERIC(19,4) NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted_at      TIMESTAMPTZ,
    deleted_by      UUID        REFERENCES users(id),
    created_by      UUID        REFERENCES users(id)
);

CREATE INDEX idx_customers_store ON customers(store_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_customers_phone ON customers(phone1) WHERE phone1 IS NOT NULL;

CREATE TABLE customer_transactions (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id         UUID        NOT NULL REFERENCES customers(id),
    transaction_type    VARCHAR(30) NOT NULL,
    amount              NUMERIC(19,4) NOT NULL,
    reference           VARCHAR(200),
    reference_id        UUID,
    note                TEXT,
    created_by          UUID        REFERENCES users(id),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_customer_tx_type CHECK (transaction_type IN (
        'SALE','PAYMENT','RETURN','ADJUSTMENT','INSTALLMENT_PAYMENT'
    ))
);

CREATE INDEX idx_customer_tx_customer ON customer_transactions(customer_id, created_at DESC);

-- ============================================================
-- INVOICE NUMBER SEQUENCE
-- ============================================================
CREATE SEQUENCE sale_invoice_seq START WITH 1 INCREMENT BY 1 NO CYCLE;
CREATE SEQUENCE purchase_invoice_seq START WITH 1 INCREMENT BY 1 NO CYCLE;

-- ============================================================
-- SALES
-- ============================================================
CREATE TABLE sales (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id            UUID        NOT NULL REFERENCES stores(id),
    customer_id         UUID        REFERENCES customers(id),
    seller_id           UUID        NOT NULL REFERENCES users(id),
    invoice_number      VARCHAR(50) UNIQUE,
    status              VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    payment_status      VARCHAR(20) NOT NULL DEFAULT 'UNPAID',
    subtotal            NUMERIC(19,4) NOT NULL DEFAULT 0,
    discount_amount     NUMERIC(19,4) NOT NULL DEFAULT 0,
    tax_amount          NUMERIC(19,4) NOT NULL DEFAULT 0,
    delivery_fee        NUMERIC(19,4) NOT NULL DEFAULT 0,
    grand_total         NUMERIC(19,4) NOT NULL DEFAULT 0,
    amount_paid         NUMERIC(19,4) NOT NULL DEFAULT 0,
    amount_remaining    NUMERIC(19,4) NOT NULL DEFAULT 0,
    notes               TEXT,
    idempotency_key     VARCHAR(100) UNIQUE,
    sale_date           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    confirmed_at        TIMESTAMPTZ,
    confirmed_by        UUID        REFERENCES users(id),
    deleted_at          TIMESTAMPTZ,
    deleted_by          UUID        REFERENCES users(id),
    void_reason         TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_sale_status CHECK (status IN ('DRAFT','CONFIRMED','VOID')),
    CONSTRAINT chk_payment_status CHECK (payment_status IN ('UNPAID','PARTIAL','PAID','INSTALLMENT')),
    CONSTRAINT chk_sale_totals CHECK (grand_total >= 0),
    CONSTRAINT chk_sale_paid CHECK (amount_paid >= 0)
);

CREATE INDEX idx_sales_store_date ON sales(store_id, sale_date DESC) WHERE deleted_at IS NULL;
CREATE INDEX idx_sales_customer ON sales(customer_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_sales_seller ON sales(seller_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_sales_status ON sales(store_id, status, payment_status) WHERE deleted_at IS NULL;

-- ============================================================
-- SALE ITEMS
-- ============================================================
CREATE TABLE sale_items (
    id                      UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    sale_id                 UUID        NOT NULL REFERENCES sales(id) ON DELETE CASCADE,
    product_id              UUID        NOT NULL REFERENCES products(id),
    serial_number_id        UUID        REFERENCES product_serial_numbers(id),
    quantity                INTEGER     NOT NULL,
    unit_price              NUMERIC(19,4) NOT NULL,
    sale_price_snapshot     NUMERIC(19,4) NOT NULL,
    purchase_cost_snapshot  NUMERIC(19,4) NOT NULL,
    discount_amount         NUMERIC(19,4) NOT NULL DEFAULT 0,
    tax_amount              NUMERIC(19,4) NOT NULL DEFAULT 0,
    line_total              NUMERIC(19,4) NOT NULL,
    CONSTRAINT chk_sale_item_qty CHECK (quantity > 0),
    CONSTRAINT chk_sale_item_price CHECK (unit_price >= 0)
);

CREATE INDEX idx_sale_items_sale ON sale_items(sale_id);
CREATE INDEX idx_sale_items_product ON sale_items(product_id);

-- ============================================================
-- SALE PAYMENTS
-- ============================================================
CREATE TABLE sale_payments (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    sale_id         UUID        NOT NULL REFERENCES sales(id),
    payment_method  VARCHAR(30) NOT NULL,
    amount          NUMERIC(19,4) NOT NULL,
    reference       VARCHAR(200),
    payment_date    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID        REFERENCES users(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_payment_method CHECK (payment_method IN (
        'CASH','CARD','BANK_TRANSFER','CHECK','MOBILE_PAYMENT','OTHER'
    )),
    CONSTRAINT chk_payment_amount CHECK (amount > 0)
);

CREATE INDEX idx_sale_payments_sale ON sale_payments(sale_id);

-- ============================================================
-- INSTALLMENT PLANS
-- ============================================================
CREATE TABLE installment_plans (
    id                          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    sale_id                     UUID        NOT NULL REFERENCES sales(id),
    customer_id                 UUID        NOT NULL REFERENCES customers(id),
    total_amount                NUMERIC(19,4) NOT NULL,
    down_payment                NUMERIC(19,4) NOT NULL DEFAULT 0,
    remaining_amount            NUMERIC(19,4) NOT NULL,
    num_installments            INTEGER     NOT NULL,
    frequency                   VARCHAR(20) NOT NULL DEFAULT 'MONTHLY',
    first_due_date              DATE        NOT NULL,
    installment_amount          NUMERIC(19,4) NOT NULL,
    last_installment_adjustment NUMERIC(19,4) NOT NULL DEFAULT 0,
    status                      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at                  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by                  UUID        REFERENCES users(id),
    CONSTRAINT chk_plan_frequency CHECK (frequency IN ('WEEKLY','BIWEEKLY','MONTHLY','CUSTOM')),
    CONSTRAINT chk_plan_status CHECK (status IN ('ACTIVE','COMPLETED','CANCELLED')),
    CONSTRAINT chk_plan_installments CHECK (num_installments > 0),
    CONSTRAINT chk_plan_remaining CHECK (remaining_amount >= 0)
);

CREATE INDEX idx_plans_customer ON installment_plans(customer_id, status);
CREATE INDEX idx_plans_sale ON installment_plans(sale_id);

CREATE TABLE installments (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    plan_id             UUID        NOT NULL REFERENCES installment_plans(id) ON DELETE CASCADE,
    installment_number  INTEGER     NOT NULL,
    amount_due          NUMERIC(19,4) NOT NULL,
    amount_paid         NUMERIC(19,4) NOT NULL DEFAULT 0,
    due_date            DATE        NOT NULL,
    paid_date           TIMESTAMPTZ,
    status              VARCHAR(20) NOT NULL DEFAULT 'DUE',
    CONSTRAINT chk_installment_status CHECK (status IN ('DUE','PARTIAL','PAID','OVERDUE','CANCELLED')),
    CONSTRAINT chk_installment_amount CHECK (amount_due > 0),
    UNIQUE (plan_id, installment_number)
);

CREATE INDEX idx_installments_plan ON installments(plan_id);
CREATE INDEX idx_installments_due ON installments(due_date, status);

CREATE TABLE installment_payments (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    installment_id  UUID        NOT NULL REFERENCES installments(id),
    plan_id         UUID        NOT NULL REFERENCES installment_plans(id),
    amount          NUMERIC(19,4) NOT NULL,
    payment_method  VARCHAR(30) NOT NULL DEFAULT 'CASH',
    reference       VARCHAR(200),
    payment_date    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID        REFERENCES users(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_inst_pay_amount CHECK (amount > 0)
);

CREATE INDEX idx_inst_payments_installment ON installment_payments(installment_id);
CREATE INDEX idx_inst_payments_plan ON installment_payments(plan_id);

-- ============================================================
-- RETURNS
-- ============================================================
CREATE TABLE returns (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id        UUID        NOT NULL REFERENCES stores(id),
    sale_id         UUID        NOT NULL REFERENCES sales(id),
    customer_id     UUID        REFERENCES customers(id),
    return_number   VARCHAR(50) UNIQUE,
    reason          TEXT,
    condition       VARCHAR(30) NOT NULL DEFAULT 'GOOD',
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    refund_amount   NUMERIC(19,4) NOT NULL DEFAULT 0,
    refund_method   VARCHAR(30),
    return_date     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID        REFERENCES users(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_return_condition CHECK (condition IN ('GOOD','DAMAGED','DEFECTIVE','PARTIAL')),
    CONSTRAINT chk_return_status CHECK (status IN ('PENDING','APPROVED','REJECTED','COMPLETED'))
);

CREATE INDEX idx_returns_sale ON returns(sale_id);
CREATE INDEX idx_returns_customer ON returns(customer_id);

CREATE TABLE return_items (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    return_id           UUID        NOT NULL REFERENCES returns(id) ON DELETE CASCADE,
    sale_item_id        UUID        NOT NULL REFERENCES sale_items(id),
    product_id          UUID        NOT NULL REFERENCES products(id),
    serial_number_id    UUID        REFERENCES product_serial_numbers(id),
    quantity            INTEGER     NOT NULL,
    unit_price          NUMERIC(19,4) NOT NULL,
    line_total          NUMERIC(19,4) NOT NULL,
    condition           VARCHAR(30) NOT NULL DEFAULT 'GOOD',
    CONSTRAINT chk_return_item_qty CHECK (quantity > 0)
);

-- ============================================================
-- WARRANTIES
-- ============================================================
CREATE TABLE warranties (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id          UUID        NOT NULL REFERENCES products(id),
    serial_number_id    UUID        REFERENCES product_serial_numbers(id),
    customer_id         UUID        REFERENCES customers(id),
    sale_id             UUID        REFERENCES sales(id),
    start_date          DATE        NOT NULL,
    end_date            DATE        NOT NULL,
    duration_months     INTEGER     NOT NULL,
    terms               TEXT,
    status              VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_warranty_status CHECK (status IN ('ACTIVE','EXPIRED','CLAIMED','CANCELLED'))
);

CREATE INDEX idx_warranties_customer ON warranties(customer_id, status);
CREATE INDEX idx_warranties_serial ON warranties(serial_number_id);
CREATE INDEX idx_warranties_end_date ON warranties(end_date, status);

CREATE TABLE warranty_claims (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    warranty_id         UUID        NOT NULL REFERENCES warranties(id),
    customer_id         UUID        REFERENCES customers(id),
    claim_number        VARCHAR(50) UNIQUE,
    claim_date          DATE        NOT NULL,
    problem_description TEXT        NOT NULL,
    device_condition    TEXT,
    action_taken        TEXT,
    supplier_id         UUID        REFERENCES suppliers(id),
    repair_center       VARCHAR(200),
    repair_cost         NUMERIC(19,4),
    status              VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    received_at         TIMESTAMPTZ,
    delivered_at        TIMESTAMPTZ,
    created_by          UUID        REFERENCES users(id),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_claim_status CHECK (status IN (
        'OPEN','RECEIVED','IN_REPAIR','WAITING_PART','READY','DELIVERED','REJECTED'
    ))
);

CREATE INDEX idx_warranty_claims_warranty ON warranty_claims(warranty_id);
CREATE INDEX idx_warranty_claims_status ON warranty_claims(status);

-- ============================================================
-- DELIVERIES
-- ============================================================
CREATE TABLE deliveries (
    id                      UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id                UUID        NOT NULL REFERENCES stores(id),
    sale_id                 UUID        NOT NULL REFERENCES sales(id),
    customer_id             UUID        REFERENCES customers(id),
    delivery_number         VARCHAR(50) UNIQUE,
    customer_address        TEXT,
    customer_phone          VARCHAR(50),
    scheduled_date          DATE,
    driver_name             VARCHAR(200),
    vehicle                 VARCHAR(200),
    delivery_fee            NUMERIC(19,4) NOT NULL DEFAULT 0,
    notes                   TEXT,
    status                  VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    recipient_name          VARCHAR(200),
    recipient_signature_url TEXT,
    proof_photo_url         TEXT,
    delivered_at            TIMESTAMPTZ,
    created_by              UUID        REFERENCES users(id),
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_delivery_status CHECK (status IN (
        'PENDING','PREPARING','READY','OUT_FOR_DELIVERY','DELIVERED','FAILED','CANCELLED'
    ))
);

CREATE INDEX idx_deliveries_sale ON deliveries(sale_id);
CREATE INDEX idx_deliveries_status ON deliveries(store_id, status);
CREATE INDEX idx_deliveries_scheduled ON deliveries(scheduled_date, status);

CREATE TABLE delivery_items (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    delivery_id     UUID        NOT NULL REFERENCES deliveries(id) ON DELETE CASCADE,
    sale_item_id    UUID        NOT NULL REFERENCES sale_items(id),
    product_id      UUID        NOT NULL REFERENCES products(id),
    quantity        INTEGER     NOT NULL,
    CONSTRAINT chk_delivery_item_qty CHECK (quantity > 0)
);

CREATE TABLE delivery_status_history (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    delivery_id     UUID        NOT NULL REFERENCES deliveries(id) ON DELETE CASCADE,
    old_status      VARCHAR(30),
    new_status      VARCHAR(30) NOT NULL,
    notes           TEXT,
    changed_by      UUID        REFERENCES users(id),
    changed_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_delivery_history_delivery ON delivery_status_history(delivery_id);

-- ============================================================
-- EXPENSES
-- ============================================================
CREATE TABLE expense_categories (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id        UUID        NOT NULL REFERENCES stores(id),
    name_ar         VARCHAR(200) NOT NULL,
    name_fr         VARCHAR(200),
    active          BOOLEAN     NOT NULL DEFAULT TRUE
);

CREATE TABLE expenses (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id        UUID        NOT NULL REFERENCES stores(id),
    category_id     UUID        REFERENCES expense_categories(id),
    description     TEXT        NOT NULL,
    amount          NUMERIC(19,4) NOT NULL,
    payment_method  VARCHAR(30) NOT NULL DEFAULT 'CASH',
    reference       VARCHAR(200),
    expense_date    DATE        NOT NULL DEFAULT CURRENT_DATE,
    created_by      UUID        REFERENCES users(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted_at      TIMESTAMPTZ,
    deleted_by      UUID        REFERENCES users(id),
    CONSTRAINT chk_expense_amount CHECK (amount > 0)
);

CREATE INDEX idx_expenses_store_date ON expenses(store_id, expense_date DESC) WHERE deleted_at IS NULL;

-- ============================================================
-- CASH REGISTERS
-- ============================================================
CREATE TABLE cash_registers (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id            UUID        NOT NULL REFERENCES stores(id),
    user_id             UUID        REFERENCES users(id),
    open_date           DATE        NOT NULL DEFAULT CURRENT_DATE,
    close_date          DATE,
    opening_balance     NUMERIC(19,4) NOT NULL DEFAULT 0,
    expected_balance    NUMERIC(19,4) NOT NULL DEFAULT 0,
    actual_balance      NUMERIC(19,4),
    difference          NUMERIC(19,4),
    status              VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    notes               TEXT,
    opened_by           UUID        REFERENCES users(id),
    closed_by           UUID        REFERENCES users(id),
    CONSTRAINT chk_register_status CHECK (status IN ('OPEN','CLOSED'))
);

CREATE INDEX idx_cash_registers_store_date ON cash_registers(store_id, open_date DESC);

CREATE TABLE cash_transactions (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    register_id         UUID        NOT NULL REFERENCES cash_registers(id),
    transaction_type    VARCHAR(30) NOT NULL,
    amount              NUMERIC(19,4) NOT NULL,
    reference_type      VARCHAR(50),
    reference_id        UUID,
    notes               TEXT,
    created_by          UUID        REFERENCES users(id),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_cash_tx_type CHECK (transaction_type IN (
        'OPENING','SALE_CASH','PAYMENT_IN','EXPENSE','WITHDRAWAL','DEPOSIT','ADJUSTMENT'
    ))
);

CREATE INDEX idx_cash_tx_register ON cash_transactions(register_id, created_at DESC);

-- ============================================================
-- SYNC RECORDS (for future Android offline sync)
-- ============================================================
CREATE TABLE sync_records (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    device_id       UUID        NOT NULL REFERENCES devices(id),
    entity_type     VARCHAR(50) NOT NULL,
    entity_id       UUID        NOT NULL,
    sync_status     VARCHAR(20) NOT NULL DEFAULT 'PENDING_SYNC',
    last_synced_at  TIMESTAMPTZ,
    conflict_data   TEXT,
    CONSTRAINT chk_sync_status CHECK (sync_status IN (
        'LOCAL_ONLY','PENDING_SYNC','SYNCED','CONFLICT','FAILED'
    ))
);

CREATE INDEX idx_sync_records_device ON sync_records(device_id, sync_status);

-- ============================================================
-- ADD FKs that were deferred (circular or ordering issues)
-- ============================================================
ALTER TABLE product_serial_numbers
    ADD CONSTRAINT fk_serial_sale_item
        FOREIGN KEY (sale_item_id) REFERENCES sale_items(id);

ALTER TABLE product_serial_numbers
    ADD CONSTRAINT fk_serial_customer
        FOREIGN KEY (customer_id) REFERENCES customers(id);
