-- ============================================================
-- V6__fix_credit_sale_integration.sql
-- Fixes critical integration gaps between Sales, POS, and Credit engine
-- ============================================================

-- ────────────────────────────────────────────────────────────
-- FIX B1: customer_transactions constraint rejects valid types
-- CreditContractService writes CREDIT_CONTRACT / EARLY_SETTLEMENT
-- / CONTRACT_CANCELLED but V3's CHECK does not allow them.
-- ────────────────────────────────────────────────────────────
ALTER TABLE customer_transactions
    DROP CONSTRAINT IF EXISTS chk_customer_tx_type;

ALTER TABLE customer_transactions
    ADD CONSTRAINT chk_customer_tx_type CHECK (transaction_type IN (
        'SALE',
        'PAYMENT',
        'RETURN',
        'ADJUSTMENT',
        'INSTALLMENT_PAYMENT',
        'CREDIT_CONTRACT',
        'DOWN_PAYMENT',
        'EARLY_SETTLEMENT',
        'CONTRACT_CANCELLED'
    ));

-- ────────────────────────────────────────────────────────────
-- FIX B2: add explicit sale_type to sales
-- ────────────────────────────────────────────────────────────
ALTER TABLE sales
    ADD COLUMN sale_type VARCHAR(20) NOT NULL DEFAULT 'CASH';

ALTER TABLE sales
    DROP CONSTRAINT IF EXISTS chk_sale_type;

ALTER TABLE sales
    ADD CONSTRAINT chk_sale_type
        CHECK (sale_type IN ('CASH', 'CREDIT', 'INSTALLMENT'));

-- Backfill from existing data
UPDATE sales SET sale_type = 'INSTALLMENT'
WHERE payment_status = 'INSTALLMENT' AND sale_type = 'CASH';

UPDATE sales SET sale_type = 'CREDIT'
WHERE payment_status IN ('UNPAID', 'PARTIAL')
  AND customer_id IS NOT NULL
  AND sale_type = 'CASH';

CREATE INDEX IF NOT EXISTS idx_sales_type
    ON sales(store_id, sale_type, sale_date DESC)
    WHERE deleted_at IS NULL;

-- ────────────────────────────────────────────────────────────
-- FIX B3: unify installment engines — link sale to credit_contract
-- ────────────────────────────────────────────────────────────
ALTER TABLE sales
    ADD COLUMN credit_contract_id UUID
        REFERENCES credit_contracts(id);

CREATE INDEX IF NOT EXISTS idx_sales_contract
    ON sales(credit_contract_id)
    WHERE credit_contract_id IS NOT NULL;

-- ────────────────────────────────────────────────────────────
-- FIX F5: align installment_plans with credit pricing engine
-- ────────────────────────────────────────────────────────────
ALTER TABLE installment_plans
    ADD COLUMN cash_price     NUMERIC(19,4),
    ADD COLUMN pricing_rule   VARCHAR(30),
    ADD COLUMN increase_amount NUMERIC(19,4) NOT NULL DEFAULT 0,
    ADD COLUMN credit_contract_id UUID
        REFERENCES credit_contracts(id);

-- Backfill legacy rows: cash_price = total_amount (no markup)
UPDATE installment_plans
SET cash_price = total_amount
WHERE cash_price IS NULL;

-- ────────────────────────────────────────────────────────────
-- FIX B4/B5: harden stock_balances against concurrent updates
-- ────────────────────────────────────────────────────────────
-- Prevent negative physical globally (defense-in-depth for app bugs)
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_physical_non_negative') THEN
        ALTER TABLE stock_balances ADD CONSTRAINT chk_physical_non_negative
            CHECK (quantity_physical >= 0);
    END IF;
END $$;

-- ────────────────────────────────────────────────────────────
-- FIX F1: add missing indexes on Returns tables
-- (SQL tables exist from V3, Java code will be added in D3)
-- ────────────────────────────────────────────────────────────
CREATE INDEX IF NOT EXISTS idx_returns_store_date
    ON returns(store_id, return_date DESC);

CREATE INDEX IF NOT EXISTS idx_return_items_product
    ON return_items(product_id);

CREATE INDEX IF NOT EXISTS idx_return_items_sale_item
    ON return_items(sale_item_id);

CREATE INDEX IF NOT EXISTS idx_return_items_serial
    ON return_items(serial_number_id)
    WHERE serial_number_id IS NOT NULL;

-- ────────────────────────────────────────────────────────────
-- FIX F7: unify warehouse filter index for POS quick lookup
-- ────────────────────────────────────────────────────────────
CREATE INDEX IF NOT EXISTS idx_stock_bal_wh_available
    ON stock_balances(warehouse_id, product_id)
    WHERE quantity_available > 0;

-- ────────────────────────────────────────────────────────────
-- Add customer_type index for POS filtering (customer lookup)
-- ────────────────────────────────────────────────────────────
CREATE INDEX IF NOT EXISTS idx_customers_type_pos
    ON customers(store_id, customer_type)
    WHERE deleted_at IS NULL;

-- ────────────────────────────────────────────────────────────
-- Sanity: ensure credit_contracts is indexed by sale
-- ────────────────────────────────────────────────────────────
CREATE INDEX IF NOT EXISTS idx_credit_contracts_sale_id
    ON credit_contracts(sale_id)
    WHERE sale_id IS NOT NULL;
