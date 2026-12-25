-- ============================================================
-- V1__init_schema.sql — Core foundation: stores, users, RBAC, audit
-- ============================================================

-- Enable UUID generation
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ============================================================
-- STORES
-- ============================================================
CREATE TABLE stores (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    name            VARCHAR(200) NOT NULL,
    address         TEXT,
    phone           VARCHAR(50),
    tax_id          VARCHAR(100),
    logo_url        TEXT,
    settings        JSONB       NOT NULL DEFAULT '{}',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ============================================================
-- USERS
-- ============================================================
CREATE TABLE users (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id        UUID        NOT NULL REFERENCES stores(id),
    username        VARCHAR(100) NOT NULL,
    email           VARCHAR(255),
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(200) NOT NULL,
    phone           VARCHAR(50),
    active          BOOLEAN     NOT NULL DEFAULT TRUE,
    last_login      TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted_at      TIMESTAMPTZ,
    deleted_by      UUID        REFERENCES users(id)
);

CREATE UNIQUE INDEX idx_users_username_store
    ON users(store_id, username)
    WHERE deleted_at IS NULL;

CREATE UNIQUE INDEX idx_users_email_store
    ON users(store_id, email)
    WHERE deleted_at IS NULL AND email IS NOT NULL;

-- ============================================================
-- ROLES & PERMISSIONS
-- ============================================================
CREATE TABLE roles (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id        UUID        NOT NULL REFERENCES stores(id),
    name            VARCHAR(100) NOT NULL,
    description     TEXT,
    system_role     BOOLEAN     NOT NULL DEFAULT FALSE
);

CREATE UNIQUE INDEX idx_roles_name_store ON roles(store_id, name);

CREATE TABLE permissions (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    code            VARCHAR(100) NOT NULL UNIQUE,
    description     TEXT,
    module          VARCHAR(100) NOT NULL
);

CREATE TABLE user_roles (
    user_id         UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id         UUID        NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE role_permissions (
    role_id         UUID        NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id   UUID        NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

-- ============================================================
-- DEVICES
-- ============================================================
CREATE TABLE devices (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id        UUID        NOT NULL REFERENCES stores(id),
    user_id         UUID        REFERENCES users(id),
    device_id       VARCHAR(255) NOT NULL,
    device_name     VARCHAR(200),
    platform        VARCHAR(50),
    active          BOOLEAN     NOT NULL DEFAULT TRUE,
    last_seen       TIMESTAMPTZ,
    registered_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX idx_devices_device_id ON devices(device_id);

-- ============================================================
-- JWT REFRESH TOKENS (for revocation)
-- ============================================================
CREATE TABLE refresh_tokens (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash      VARCHAR(255) NOT NULL UNIQUE,
    device_id       UUID        REFERENCES devices(id),
    expires_at      TIMESTAMPTZ NOT NULL,
    revoked         BOOLEAN     NOT NULL DEFAULT FALSE,
    revoked_at      TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id);
CREATE INDEX idx_refresh_tokens_hash ON refresh_tokens(token_hash);

-- ============================================================
-- AUDIT LOGS (append-only, never delete)
-- ============================================================
CREATE TABLE audit_logs (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id        UUID        REFERENCES stores(id),
    user_id         UUID        REFERENCES users(id),
    device_id       UUID        REFERENCES devices(id),
    action          VARCHAR(100) NOT NULL,
    entity_type     VARCHAR(100) NOT NULL,
    entity_id       UUID,
    old_value       TEXT,
    new_value       TEXT,
    ip_address      VARCHAR(50),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_logs_store_action ON audit_logs(store_id, action);
CREATE INDEX idx_audit_logs_entity ON audit_logs(entity_type, entity_id);
CREATE INDEX idx_audit_logs_created ON audit_logs(created_at DESC);

-- ============================================================
-- SEED: Default permissions
-- ============================================================
INSERT INTO permissions (id, code, description, module) VALUES
-- Auth
(gen_random_uuid(), 'AUTH_LOGIN',               'Login to system',                  'auth'),
-- Products
(gen_random_uuid(), 'PRODUCT_VIEW',             'View products',                    'products'),
(gen_random_uuid(), 'PRODUCT_CREATE',           'Create products',                  'products'),
(gen_random_uuid(), 'PRODUCT_UPDATE',           'Update products',                  'products'),
(gen_random_uuid(), 'PRODUCT_DELETE',           'Delete products',                  'products'),
(gen_random_uuid(), 'PRODUCT_VIEW_COST',        'View purchase cost price',         'products'),
-- Inventory
(gen_random_uuid(), 'STOCK_VIEW',               'View stock levels',                'inventory'),
(gen_random_uuid(), 'STOCK_ADJUST',             'Manual stock adjustment',          'inventory'),
(gen_random_uuid(), 'STOCK_ALLOW_NEGATIVE',     'Allow negative stock',             'inventory'),
(gen_random_uuid(), 'STOCK_TRANSFER',           'Transfer stock between warehouses','inventory'),
-- Sales
(gen_random_uuid(), 'SALE_CREATE',              'Create a sale',                    'sales'),
(gen_random_uuid(), 'SALE_VIEW',                'View all sales',                   'sales'),
(gen_random_uuid(), 'SALE_VIEW_OWN',            'View own sales only',              'sales'),
(gen_random_uuid(), 'SALE_CANCEL',              'Cancel/void a sale',               'sales'),
(gen_random_uuid(), 'SALE_APPLY_DISCOUNT',      'Apply discounts',                  'sales'),
(gen_random_uuid(), 'SALE_DISCOUNT_OVERRIDE',   'Override discount limits',         'sales'),
(gen_random_uuid(), 'SALE_BELOW_COST',          'Sell below cost price',            'sales'),
-- Payments
(gen_random_uuid(), 'PAYMENT_CREATE',           'Record a payment',                 'sales'),
(gen_random_uuid(), 'PAYMENT_VIEW',             'View all payments',                'sales'),
-- Customers
(gen_random_uuid(), 'CUSTOMER_VIEW',            'View customers',                   'customers'),
(gen_random_uuid(), 'CUSTOMER_CREATE',          'Create customers',                 'customers'),
(gen_random_uuid(), 'CUSTOMER_UPDATE',          'Update customers',                 'customers'),
(gen_random_uuid(), 'CUSTOMER_DELETE',          'Delete customers',                 'customers'),
-- Installments
(gen_random_uuid(), 'INSTALLMENT_VIEW',         'View installments',                'installments'),
(gen_random_uuid(), 'INSTALLMENT_CREATE',       'Create installment plans',         'installments'),
(gen_random_uuid(), 'INSTALLMENT_PAY',          'Record installment payments',      'installments'),
-- Purchases
(gen_random_uuid(), 'PURCHASE_VIEW',            'View purchases',                   'purchases'),
(gen_random_uuid(), 'PURCHASE_CREATE',          'Create purchase invoices',         'purchases'),
(gen_random_uuid(), 'PURCHASE_CONFIRM',         'Confirm purchase invoices',        'purchases'),
(gen_random_uuid(), 'PURCHASE_CANCEL',          'Cancel purchase invoices',         'purchases'),
(gen_random_uuid(), 'SUPPLIER_VIEW',            'View suppliers',                   'purchases'),
(gen_random_uuid(), 'SUPPLIER_CREATE',          'Create suppliers',                 'purchases'),
(gen_random_uuid(), 'SUPPLIER_UPDATE',          'Update suppliers',                 'purchases'),
-- Warranties
(gen_random_uuid(), 'WARRANTY_VIEW',            'View warranties',                  'warranties'),
(gen_random_uuid(), 'WARRANTY_MANAGE',          'Manage warranty claims',           'warranties'),
-- Deliveries
(gen_random_uuid(), 'DELIVERY_VIEW',            'View deliveries',                  'deliveries'),
(gen_random_uuid(), 'DELIVERY_MANAGE',          'Manage deliveries',                'deliveries'),
(gen_random_uuid(), 'DELIVERY_UPDATE_STATUS',   'Update delivery status',           'deliveries'),
-- Returns
(gen_random_uuid(), 'RETURN_CREATE',            'Process returns',                  'sales'),
(gen_random_uuid(), 'RETURN_VIEW',              'View returns',                     'sales'),
-- Reports
(gen_random_uuid(), 'REPORT_SALES',             'View sales reports',               'reports'),
(gen_random_uuid(), 'REPORT_PROFIT',            'View profit reports',              'reports'),
(gen_random_uuid(), 'REPORT_STOCK',             'View stock reports',               'reports'),
(gen_random_uuid(), 'REPORT_CUSTOMERS',         'View customer reports',            'reports'),
(gen_random_uuid(), 'REPORT_SUPPLIERS',         'View supplier reports',            'reports'),
-- Expenses & Cash
(gen_random_uuid(), 'EXPENSE_VIEW',             'View expenses',                    'expenses'),
(gen_random_uuid(), 'EXPENSE_CREATE',           'Create expenses',                  'expenses'),
(gen_random_uuid(), 'CASH_REGISTER_OPEN',       'Open cash register',               'cash'),
(gen_random_uuid(), 'CASH_REGISTER_CLOSE',      'Close cash register',              'cash'),
-- Users & System
(gen_random_uuid(), 'USER_VIEW',                'View users',                       'users'),
(gen_random_uuid(), 'USER_CREATE',              'Create users',                     'users'),
(gen_random_uuid(), 'USER_UPDATE',              'Update users',                     'users'),
(gen_random_uuid(), 'USER_DELETE',              'Delete users',                     'users'),
(gen_random_uuid(), 'ROLE_MANAGE',              'Manage roles and permissions',     'users'),
(gen_random_uuid(), 'SETTINGS_VIEW',            'View settings',                    'system'),
(gen_random_uuid(), 'SETTINGS_UPDATE',          'Update settings',                  'system'),
(gen_random_uuid(), 'AUDIT_VIEW',               'View audit logs',                  'system'),
(gen_random_uuid(), 'DEVICE_MANAGE',            'Manage devices',                   'system'),
(gen_random_uuid(), 'BACKUP_MANAGE',            'Manage backups',                   'system');
