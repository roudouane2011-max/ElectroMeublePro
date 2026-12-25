-- ============================================================
-- V4__purchases.sql — Purchase orders, GRs, invoices, AI scan
-- ============================================================

CREATE TABLE purchase_orders (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id        UUID        NOT NULL REFERENCES stores(id),
    supplier_id     UUID        NOT NULL REFERENCES suppliers(id),
    po_number       VARCHAR(50) UNIQUE NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    order_date      DATE        NOT NULL DEFAULT CURRENT_DATE,
    expected_date   DATE,
    notes           TEXT,
    created_by      UUID        REFERENCES users(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_po_status CHECK (status IN ('DRAFT','SENT','PARTIALLY_RECEIVED','RECEIVED','CANCELLED'))
);

CREATE INDEX idx_po_supplier ON purchase_orders(supplier_id, status);

CREATE TABLE purchase_order_items (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    purchase_order_id   UUID        NOT NULL REFERENCES purchase_orders(id) ON DELETE CASCADE,
    product_id          UUID        NOT NULL REFERENCES products(id),
    quantity_ordered    INTEGER     NOT NULL,
    quantity_received   INTEGER     NOT NULL DEFAULT 0,
    unit_price          NUMERIC(19,4) NOT NULL,
    CONSTRAINT chk_po_item_qty CHECK (quantity_ordered > 0),
    CONSTRAINT chk_po_item_received CHECK (quantity_received >= 0)
);

CREATE TABLE goods_receipts (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id        UUID        NOT NULL REFERENCES stores(id),
    purchase_order_id UUID      REFERENCES purchase_orders(id),
    supplier_id     UUID        NOT NULL REFERENCES suppliers(id),
    receipt_number  VARCHAR(50) UNIQUE NOT NULL,
    receipt_date    DATE        NOT NULL DEFAULT CURRENT_DATE,
    notes           TEXT,
    created_by      UUID        REFERENCES users(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE goods_receipt_items (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    goods_receipt_id    UUID        NOT NULL REFERENCES goods_receipts(id) ON DELETE CASCADE,
    product_id          UUID        NOT NULL REFERENCES products(id),
    warehouse_id        UUID        NOT NULL REFERENCES warehouses(id),
    location_id         UUID        REFERENCES warehouse_locations(id),
    quantity_expected   INTEGER     NOT NULL DEFAULT 0,
    quantity_received   INTEGER     NOT NULL,
    quantity_damaged    INTEGER     NOT NULL DEFAULT 0,
    damage_notes        TEXT,
    CONSTRAINT chk_gr_item_received CHECK (quantity_received >= 0)
);

CREATE TABLE purchases (
    id                      UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id                UUID        NOT NULL REFERENCES stores(id),
    supplier_id             UUID        NOT NULL REFERENCES suppliers(id),
    goods_receipt_id        UUID        REFERENCES goods_receipts(id),
    invoice_number          VARCHAR(100) NOT NULL,
    status                  VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    invoice_date            DATE        NOT NULL,
    received_date           DATE,
    due_date                DATE,
    payment_terms           VARCHAR(200),
    subtotal                NUMERIC(19,4) NOT NULL DEFAULT 0,
    tax_total               NUMERIC(19,4) NOT NULL DEFAULT 0,
    extra_costs             NUMERIC(19,4) NOT NULL DEFAULT 0,
    grand_total             NUMERIC(19,4) NOT NULL DEFAULT 0,
    amount_paid             NUMERIC(19,4) NOT NULL DEFAULT 0,
    amount_remaining        NUMERIC(19,4) NOT NULL DEFAULT 0,
    control_total_note      TEXT,
    file_url                TEXT,
    idempotency_key         VARCHAR(100) UNIQUE,
    created_by              UUID        REFERENCES users(id),
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    confirmed_at            TIMESTAMPTZ,
    confirmed_by            UUID        REFERENCES users(id),
    deleted_at              TIMESTAMPTZ,
    deleted_by              UUID        REFERENCES users(id),
    void_reason             TEXT,
    UNIQUE (supplier_id, invoice_number),
    CONSTRAINT chk_purchase_status CHECK (status IN (
        'DRAFT','CONFIRMED','PARTIALLY_PAID','PAID','VOID'
    )),
    CONSTRAINT chk_purchase_totals CHECK (grand_total >= 0),
    CONSTRAINT chk_purchase_paid CHECK (amount_paid >= 0)
);

CREATE INDEX idx_purchases_supplier ON purchases(supplier_id, status) WHERE deleted_at IS NULL;
CREATE INDEX idx_purchases_store_date ON purchases(store_id, invoice_date DESC) WHERE deleted_at IS NULL;
CREATE INDEX idx_purchases_due_date ON purchases(due_date, status) WHERE deleted_at IS NULL;

CREATE TABLE purchase_items (
    id                      UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    purchase_id             UUID        NOT NULL REFERENCES purchases(id) ON DELETE CASCADE,
    product_id              UUID        NOT NULL REFERENCES products(id),
    warehouse_id            UUID        NOT NULL REFERENCES warehouses(id),
    location_id             UUID        REFERENCES warehouse_locations(id),
    quantity                INTEGER     NOT NULL,
    unit_price              NUMERIC(19,4) NOT NULL,
    discount_amount         NUMERIC(19,4) NOT NULL DEFAULT 0,
    tax_amount              NUMERIC(19,4) NOT NULL DEFAULT 0,
    line_total              NUMERIC(19,4) NOT NULL,
    landed_cost_share       NUMERIC(19,4) NOT NULL DEFAULT 0,
    purchase_cost_snapshot  NUMERIC(19,4) NOT NULL,
    CONSTRAINT chk_pur_item_qty CHECK (quantity > 0),
    CONSTRAINT chk_pur_item_price CHECK (unit_price >= 0)
);

CREATE INDEX idx_purchase_items_purchase ON purchase_items(purchase_id);
CREATE INDEX idx_purchase_items_product ON purchase_items(product_id);

-- Link serial numbers to purchase items
ALTER TABLE product_serial_numbers
    ADD CONSTRAINT fk_serial_purchase_item
        FOREIGN KEY (purchase_item_id) REFERENCES purchase_items(id);

CREATE TABLE purchase_payments (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    purchase_id     UUID        NOT NULL REFERENCES purchases(id),
    payment_method  VARCHAR(30) NOT NULL,
    amount          NUMERIC(19,4) NOT NULL,
    reference       VARCHAR(200),
    payment_date    DATE        NOT NULL DEFAULT CURRENT_DATE,
    notes           TEXT,
    created_by      UUID        REFERENCES users(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_pur_pay_amount CHECK (amount > 0)
);

CREATE INDEX idx_purchase_payments_purchase ON purchase_payments(purchase_id);

CREATE TABLE purchase_returns (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    purchase_id     UUID        NOT NULL REFERENCES purchases(id),
    supplier_id     UUID        NOT NULL REFERENCES suppliers(id),
    return_number   VARCHAR(50) UNIQUE,
    reason          TEXT        NOT NULL,
    return_date     DATE        NOT NULL DEFAULT CURRENT_DATE,
    total_amount    NUMERIC(19,4) NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_by      UUID        REFERENCES users(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_pur_return_status CHECK (status IN ('PENDING','APPROVED','COMPLETED','CANCELLED'))
);

CREATE TABLE purchase_return_items (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    purchase_return_id  UUID        NOT NULL REFERENCES purchase_returns(id) ON DELETE CASCADE,
    purchase_item_id    UUID        NOT NULL REFERENCES purchase_items(id),
    product_id          UUID        NOT NULL REFERENCES products(id),
    quantity            INTEGER     NOT NULL,
    unit_price          NUMERIC(19,4) NOT NULL,
    line_total          NUMERIC(19,4) NOT NULL,
    CONSTRAINT chk_pur_ret_item_qty CHECK (quantity > 0)
);

CREATE TABLE supplier_credit_notes (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    supplier_id         UUID        NOT NULL REFERENCES suppliers(id),
    purchase_return_id  UUID        REFERENCES purchase_returns(id),
    credit_note_number  VARCHAR(50) UNIQUE,
    amount              NUMERIC(19,4) NOT NULL,
    status              VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    issued_date         DATE        NOT NULL DEFAULT CURRENT_DATE,
    created_by          UUID        REFERENCES users(id),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_credit_note_status CHECK (status IN ('PENDING','APPLIED','CANCELLED'))
);

CREATE TABLE purchase_attachments (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    purchase_id     UUID        NOT NULL REFERENCES purchases(id) ON DELETE CASCADE,
    file_url        TEXT        NOT NULL,
    file_name       VARCHAR(300),
    file_type       VARCHAR(100),
    uploaded_by     UUID        REFERENCES users(id),
    uploaded_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ============================================================
-- AI INVOICE SCAN
-- ============================================================
CREATE TABLE invoice_scans (
    id                      UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    supplier_id             UUID        REFERENCES suppliers(id),
    file_url                TEXT        NOT NULL,
    image_sha256            VARCHAR(64) NOT NULL,
    status                  VARCHAR(20) NOT NULL DEFAULT 'UPLOADED',
    raw_ai_json             TEXT,
    model                   VARCHAR(200),
    confidence_summary      NUMERIC(5,4),
    converted_purchase_id   UUID        REFERENCES purchases(id),
    created_by              UUID        REFERENCES users(id),
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_scan_status CHECK (status IN (
        'UPLOADED','EXTRACTING','NEEDS_REVIEW','CONVERTED_TO_DRAFT','FAILED','DISCARDED'
    ))
);

CREATE UNIQUE INDEX idx_invoice_scans_sha256 ON invoice_scans(image_sha256);
CREATE INDEX idx_invoice_scans_status ON invoice_scans(status);

CREATE TABLE invoice_scan_corrections (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    scan_id         UUID        NOT NULL REFERENCES invoice_scans(id) ON DELETE CASCADE,
    field_name      VARCHAR(100) NOT NULL,
    ai_value        TEXT,
    final_value     TEXT,
    user_id         UUID        REFERENCES users(id),
    corrected_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE supplier_product_aliases (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    supplier_id         UUID        NOT NULL REFERENCES suppliers(id),
    supplier_reference  VARCHAR(300) NOT NULL,
    product_id          UUID        NOT NULL REFERENCES products(id),
    created_by          UUID        REFERENCES users(id),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (supplier_id, supplier_reference)
);

-- ============================================================
-- SEED: Default system roles for first store
-- These are templates; actual roles are store-scoped
-- ============================================================
-- (Actual seeding done programmatically on first store creation)
