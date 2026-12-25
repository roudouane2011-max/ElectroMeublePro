-- Stock inventory count sessions

CREATE SEQUENCE IF NOT EXISTS inventory_count_seq START WITH 1 INCREMENT BY 1 NO CYCLE;

CREATE TABLE IF NOT EXISTS inventory_counts (
    id                      UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id                UUID        NOT NULL REFERENCES stores(id),
    warehouse_id            UUID        NOT NULL REFERENCES warehouses(id),
    count_number            VARCHAR(50) NOT NULL UNIQUE,
    status                  VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    notes                   TEXT,
    started_by              UUID        REFERENCES users(id),
    started_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_by            UUID        REFERENCES users(id),
    completed_at            TIMESTAMPTZ,
    total_items             INTEGER     NOT NULL DEFAULT 0,
    items_with_difference   INTEGER     NOT NULL DEFAULT 0,
    total_shortage_qty      INTEGER     NOT NULL DEFAULT 0,
    total_surplus_qty       INTEGER     NOT NULL DEFAULT 0,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_count_status CHECK (status IN ('DRAFT','IN_PROGRESS','COMPLETED','CANCELLED'))
);

CREATE INDEX IF NOT EXISTS idx_counts_store ON inventory_counts(store_id, status, started_at DESC);
CREATE INDEX IF NOT EXISTS idx_counts_warehouse ON inventory_counts(warehouse_id, status);

CREATE TABLE IF NOT EXISTS inventory_count_items (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    count_id        UUID        NOT NULL REFERENCES inventory_counts(id) ON DELETE CASCADE,
    product_id      UUID        NOT NULL REFERENCES products(id),
    expected_qty    INTEGER     NOT NULL,
    counted_qty     INTEGER,
    difference      INTEGER,
    notes           TEXT,
    UNIQUE (count_id, product_id)
);

CREATE INDEX IF NOT EXISTS idx_count_items_count ON inventory_count_items(count_id);