-- ============================================================
-- V12__product_promotions.sql
-- Promotion period, active status, review flag, and audit metadata
-- ============================================================

ALTER TABLE products
    ADD COLUMN IF NOT EXISTS promo_start TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS promo_end TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS promo_active BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS promo_created_by UUID REFERENCES users(id),
    ADD COLUMN IF NOT EXISTS promo_review_needed BOOLEAN NOT NULL DEFAULT FALSE;

-- Backward compatibility: existing discount_price becomes open-ended active promo flagged for review
UPDATE products
SET promo_active = TRUE,
    promo_review_needed = TRUE
WHERE discount_price IS NOT NULL AND discount_price > 0;
