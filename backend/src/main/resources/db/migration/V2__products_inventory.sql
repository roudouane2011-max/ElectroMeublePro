-- ============================================================
-- V2__products_inventory.sql — Products, categories, brands, stock
-- ============================================================

-- ============================================================
-- CATEGORIES
-- ============================================================
CREATE TABLE categories (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id        UUID        NOT NULL REFERENCES stores(id),
    parent_id       UUID        REFERENCES categories(id),
    name_ar         VARCHAR(200) NOT NULL,
    name_fr         VARCHAR(200),
    name_en         VARCHAR(200),
    icon            VARCHAR(100),
    sort_order      INTEGER     NOT NULL DEFAULT 0,
    active          BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted_at      TIMESTAMPTZ
);

CREATE INDEX idx_categories_store ON categories(store_id) WHERE deleted_at IS NULL;

-- ============================================================
-- BRANDS
-- ============================================================
CREATE TABLE brands (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id        UUID        NOT NULL REFERENCES stores(id),
    name            VARCHAR(200) NOT NULL,
    country         VARCHAR(100),
    logo_url        TEXT,
    active          BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX idx_brands_name_store ON brands(store_id, name);

-- ============================================================
-- PRODUCTS
-- ============================================================
CREATE TABLE products (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id            UUID        NOT NULL REFERENCES stores(id),
    category_id         UUID        REFERENCES categories(id),
    brand_id            UUID        REFERENCES brands(id),
    sku                 VARCHAR(100) NOT NULL,
    barcode             VARCHAR(100),
    name_ar             VARCHAR(300) NOT NULL,
    name_fr             VARCHAR(300),
    name_en             VARCHAR(300),
    model               VARCHAR(200),
    product_type        VARCHAR(50) NOT NULL DEFAULT 'OTHER',
    description_ar      TEXT,
    description_fr      TEXT,
    purchase_price      NUMERIC(19,4) NOT NULL DEFAULT 0,
    retail_price        NUMERIC(19,4) NOT NULL DEFAULT 0,
    wholesale_price     NUMERIC(19,4),
    discount_price      NUMERIC(19,4),
    tax_rate            NUMERIC(5,2) NOT NULL DEFAULT 0,
    unit                VARCHAR(50) NOT NULL DEFAULT 'UNIT',
    weight_kg           NUMERIC(10,3),
    length_cm           NUMERIC(10,2),
    width_cm            NUMERIC(10,2),
    height_cm           NUMERIC(10,2),
    color               VARCHAR(100),
    material            VARCHAR(200),
    num_pieces          INTEGER,
    design_group        VARCHAR(200),
    custom_order        BOOLEAN     NOT NULL DEFAULT FALSE,
    assembly_cost       NUMERIC(19,4),
    delivery_cost       NUMERIC(19,4),
    has_serial_number   BOOLEAN     NOT NULL DEFAULT FALSE,
    warranty_months     INTEGER     NOT NULL DEFAULT 0,
    active              BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID        REFERENCES users(id),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_by          UUID        REFERENCES users(id),
    deleted_at          TIMESTAMPTZ,
    deleted_by          UUID        REFERENCES users(id),
    CONSTRAINT chk_product_type CHECK (product_type IN (
        'APPLIANCE','ELECTRONICS','SMALL_APPLIANCE','FURNITURE',
        'BEDROOM','SOFA','TABLE','CHAIR','WARDROBE','ACCESSORY','BUNDLE','OTHER'
    )),
    CONSTRAINT chk_retail_price_positive CHECK (retail_price >= 0),
    CONSTRAINT chk_purchase_price_positive CHECK (purchase_price >= 0),
    CONSTRAINT chk_tax_rate_range CHECK (tax_rate BETWEEN 0 AND 100)
);

CREATE UNIQUE INDEX idx_products_sku_store ON products(store_id, sku) WHERE deleted_at IS NULL;
CREATE INDEX idx_products_barcode ON products(barcode) WHERE barcode IS NOT NULL;
CREATE INDEX idx_products_category ON products(category_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_products_store_active ON products(store_id, active) WHERE deleted_at IS NULL;

-- ============================================================
-- PRODUCT IMAGES
-- ============================================================
CREATE TABLE product_images (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id      UUID        NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    image_url       TEXT        NOT NULL,
    is_primary      BOOLEAN     NOT NULL DEFAULT FALSE,
    sort_order      INTEGER     NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_product_images_product ON product_images(product_id);

-- ============================================================
-- PRODUCT VARIANTS
-- ============================================================
CREATE TABLE product_variants (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id      UUID        NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    sku_variant     VARCHAR(100),
    color           VARCHAR(100),
    size            VARCHAR(100),
    price_adjustment NUMERIC(19,4) NOT NULL DEFAULT 0,
    active          BOOLEAN     NOT NULL DEFAULT TRUE
);

-- ============================================================
-- PRODUCT BUNDLES
-- ============================================================
CREATE TABLE product_bundles (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id        UUID        NOT NULL REFERENCES stores(id),
    name_ar         VARCHAR(300) NOT NULL,
    name_fr         VARCHAR(300),
    bundle_price    NUMERIC(19,4) NOT NULL,
    active          BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE product_bundle_items (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    bundle_id       UUID        NOT NULL REFERENCES product_bundles(id) ON DELETE CASCADE,
    product_id      UUID        NOT NULL REFERENCES products(id),
    quantity        INTEGER     NOT NULL DEFAULT 1,
    CONSTRAINT chk_bundle_qty_positive CHECK (quantity > 0)
);

-- ============================================================
-- PRODUCT SERIAL NUMBERS
-- ============================================================
CREATE TABLE product_serial_numbers (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id          UUID        NOT NULL REFERENCES products(id),
    serial_number       VARCHAR(200) NOT NULL,
    serial_status       VARCHAR(30) NOT NULL DEFAULT 'IN_STOCK',
    purchase_item_id    UUID,   -- FK added in V3 after purchase_items table
    sale_item_id        UUID,   -- FK added in V3 after sale_items table
    customer_id         UUID,   -- FK added in V3 after customers table
    sold_at             TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_serial_status CHECK (serial_status IN (
        'IN_STOCK','SOLD','RETURNED','DAMAGED','RESERVED'
    ))
);

CREATE UNIQUE INDEX idx_serial_numbers_unique ON product_serial_numbers(serial_number);
CREATE INDEX idx_serial_numbers_product ON product_serial_numbers(product_id, serial_status);

-- ============================================================
-- WAREHOUSES
-- ============================================================
CREATE TABLE warehouses (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id        UUID        NOT NULL REFERENCES stores(id),
    name            VARCHAR(200) NOT NULL,
    location_type   VARCHAR(50) NOT NULL DEFAULT 'MAIN_STORE',
    address         TEXT,
    active          BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_warehouse_type CHECK (location_type IN (
        'MAIN_STORE','WAREHOUSE','DISPLAY_AREA','RESERVED_AREA','OTHER'
    ))
);

CREATE TABLE warehouse_locations (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    warehouse_id    UUID        NOT NULL REFERENCES warehouses(id) ON DELETE CASCADE,
    code            VARCHAR(50) NOT NULL,
    name            VARCHAR(200),
    description     TEXT,
    active          BOOLEAN     NOT NULL DEFAULT TRUE
);

CREATE UNIQUE INDEX idx_warehouse_locations_code ON warehouse_locations(warehouse_id, code);

-- ============================================================
-- STOCK MOVEMENTS (source of truth — never delete)
-- ============================================================
CREATE TABLE stock_movements (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id        UUID        NOT NULL REFERENCES stores(id),
    product_id      UUID        NOT NULL REFERENCES products(id),
    warehouse_id    UUID        NOT NULL REFERENCES warehouses(id),
    location_id     UUID        REFERENCES warehouse_locations(id),
    movement_type   VARCHAR(30) NOT NULL,
    quantity_change INTEGER     NOT NULL,
    unit_cost       NUMERIC(19,4),
    reference_type  VARCHAR(50),
    reference_id    UUID,
    notes           TEXT,
    created_by      UUID        REFERENCES users(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_movement_type CHECK (movement_type IN (
        'PURCHASE','SALE','RETURN_IN','RETURN_OUT',
        'DAMAGE','ADJUSTMENT','TRANSFER_IN','TRANSFER_OUT',
        'RESERVATION','RESERVATION_RELEASE','OPENING'
    ))
);

CREATE INDEX idx_stock_movements_product ON stock_movements(product_id);
CREATE INDEX idx_stock_movements_warehouse ON stock_movements(warehouse_id);
CREATE INDEX idx_stock_movements_created ON stock_movements(created_at DESC);
CREATE INDEX idx_stock_movements_reference ON stock_movements(reference_type, reference_id);

-- ============================================================
-- STOCK BALANCES (denormalized cache, updated in same TX as movements)
-- ============================================================
CREATE TABLE stock_balances (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id          UUID        NOT NULL REFERENCES products(id),
    warehouse_id        UUID        NOT NULL REFERENCES warehouses(id),
    location_id         UUID        REFERENCES warehouse_locations(id),
    quantity_physical   INTEGER     NOT NULL DEFAULT 0,
    quantity_reserved   INTEGER     NOT NULL DEFAULT 0,
    quantity_available  INTEGER     NOT NULL DEFAULT 0,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_physical_non_negative CHECK (quantity_physical >= 0),
    CONSTRAINT chk_reserved_non_negative CHECK (quantity_reserved >= 0),
    UNIQUE (product_id, warehouse_id, location_id)
);

CREATE INDEX idx_stock_balances_product ON stock_balances(product_id);
CREATE INDEX idx_stock_balances_warehouse ON stock_balances(warehouse_id);
CREATE INDEX idx_stock_balances_available ON stock_balances(product_id, quantity_available);

-- ============================================================
-- STOCK RESERVATIONS
-- ============================================================
CREATE TABLE stock_reservations (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id          UUID        NOT NULL REFERENCES products(id),
    warehouse_id        UUID        NOT NULL REFERENCES warehouses(id),
    reference_type      VARCHAR(50),
    reference_id        UUID,
    quantity_reserved   INTEGER     NOT NULL,
    status              VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    reserved_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    released_at         TIMESTAMPTZ,
    CONSTRAINT chk_reservation_qty CHECK (quantity_reserved > 0),
    CONSTRAINT chk_reservation_status CHECK (status IN ('ACTIVE','RELEASED','CANCELLED'))
);

-- ============================================================
-- NOTIFICATIONS
-- ============================================================
CREATE TABLE notifications (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id            UUID        NOT NULL REFERENCES stores(id),
    user_id             UUID        REFERENCES users(id),
    notification_type   VARCHAR(50) NOT NULL,
    title               VARCHAR(300) NOT NULL,
    message             TEXT,
    is_read             BOOLEAN     NOT NULL DEFAULT FALSE,
    reference_id        UUID,
    reference_type      VARCHAR(50),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notifications_user_unread ON notifications(user_id, is_read, created_at DESC);
