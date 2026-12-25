# ElectroFurniture — Retail Management System Architecture

## 1. System Overview

ElectroFurniture is a high-reliability, multi-tier retail management system tailored for furniture and home appliances.

### Architecture Diagram
```
┌─────────────────────────────────┐       ┌─────────────────────────────────┐
│     Desktop Client (JavaFX)     │       │    Mobile Client (Android/Kt)   │
│  - Barcode Scanner / POS UI     │       │  - Offline Room DB              │
│  - Thermal & A4 Printing        │       │  - Camera Barcode Scanner       │
│  - Local License Verification   │       │  - Background Sync Engine       │
└────────────────┬────────────────┘       └────────────────┬────────────────┘
                 │ (REST API / HTTPS / LAN)                │
                 └───────────────────┬─────────────────────┘
                                     ▼
                  ┌─────────────────────────────────────┐
                  │    Backend Server (Spring Boot)     │
                  │   Running on store server/PC        │
                  │   - REST API Controllers            │
                  │   - Business Logic & RBAC Security  │
                  │   - Idempotency & Concurrency       │
                  │   - Stock Movement Invariants       │
                  │   - AI Invoice Extraction Adapter   │
                  │   - Audit Logger & Event Publisher  │
                  └──────────────────┬──────────────────┘
                                     │ (JDBC / Flyway)
                                     ▼
                  ┌─────────────────────────────────────┐
                  │      PostgreSQL 18 Database         │
                  │      Database: electrofurniture     │
                  │      Port: 5432                     │
                  └─────────────────────────────────────┘
```

---

## 2. Core Architectural Principles & Invariants

1. **Local Autonomy:** Backend and PostgreSQL operate directly on the shop server machine. No active internet connection is required for day-to-day point of sale operations.
2. **REST-Only Data Access:** Clients never communicate directly with the database. All operations transit through the REST API with full authentication and authorization.
3. **Immutability of Confirmed Invoices:** Once a sales invoice or supplier invoice transitions to `CONFIRMED`, it cannot be deleted or directly edited. Modifications require explicit `VOID/CANCEL` actions or dedicated Return/Credit Note operations.
4. **Single Source of Truth for Stock:** Direct updates to `stock_balances` are strictly forbidden. Every quantity change occurs via an atomic `stock_movements` record, and `stock_balances` is calculated and updated in the same transaction.
5. **Exact Monetary Arithmetic:** All monetary amounts use `NUMERIC(19,4)` in PostgreSQL and `BigDecimal` with explicit rounding (`HALF_UP`) in Java. Float and double are strictly banned.
6. **Snapshotting:** Sales items and purchase items capture immutable price and cost snapshots (`sale_price_snapshot`, `purchase_cost_snapshot`) at time of transaction to safeguard historical profit margins.
7. **Idempotency Keys:** Every sensitive mutation (sales creation, payments, supplier invoice confirmation) carries a unique UUID idempotency key to prevent accidental duplicate execution.

---

## 3. Complete Database Entity Relationship (ERD)

```mermaid
erDiagram
    %% Core & Users
    stores ||--o{ users : "employs"
    stores ||--o{ warehouses : "owns"
    stores ||--o{ devices : "registers"
    stores ||--o{ audit_logs : "records"
    users ||--o{ user_roles : "assigned"
    roles ||--o{ user_roles : "grouped"
    roles ||--o{ role_permissions : "grants"
    permissions ||--o{ role_permissions : "defined"

    %% Catalog
    stores ||--o{ products : "manages"
    categories ||--o{ products : "classifies"
    brands ||--o{ products : "brands"
    products ||--o{ product_images : "has"
    products ||--o{ product_variants : "has"
    products ||--o{ product_bundles : "parent"
    products ||--o{ product_bundle_items : "child"
    product_bundles ||--o{ product_bundle_items : "contains"
    products ||--o{ product_serial_numbers : "tracked_by"

    %% Inventory
    warehouses ||--o{ warehouse_locations : "contains"
    products ||--o{ stock_movements : "moves"
    warehouses ||--o{ stock_movements : "stores"
    products ||--o{ stock_balances : "balance_of"
    warehouses ||--o{ stock_balances : "located_at"
    products ||--o{ stock_reservations : "reserves"

    %% Suppliers & Purchases
    stores ||--o{ suppliers : "engages"
    suppliers ||--o{ supplier_transactions : "tracks"
    suppliers ||--o{ supplier_product_aliases : "aliases"
    suppliers ||--o{ purchase_orders : "receives"
    purchase_orders ||--o{ purchase_order_items : "contains"
    suppliers ||--o{ purchases : "bills"
    purchases ||--o{ purchase_items : "contains"
    purchases ||--o{ purchase_payments : "paid_by"
    purchases ||--o{ goods_receipts : "delivered_as"
    goods_receipts ||--o{ goods_receipt_items : "contains"
    purchases ||--o{ purchase_returns : "returned_via"
    purchase_returns ||--o{ purchase_return_items : "contains"
    suppliers ||--o{ supplier_credit_notes : "credited_by"
    purchases ||--o{ purchase_attachments : "attaches"
    suppliers ||--o{ invoice_scans : "scanned_for"
    invoice_scans ||--o{ invoice_scan_corrections : "learns_from"

    %% Customers & Sales
    stores ||--o{ customers : "serves"
    customers ||--o{ customer_transactions : "transacts"
    customers ||--o{ sales : "purchases"
    sales ||--o{ sale_items : "contains"
    sales ||--o{ sale_payments : "paid_by"
    sales ||--o{ returns : "refunded_by"
    returns ||--o{ return_items : "contains"

    %% Installments
    sales ||--o| installment_plans : "financed_by"
    installment_plans ||--o{ installments : "schedules"
    installments ||--o{ installment_payments : "collects"

    %% Warranties & Deliveries
    sales ||--o{ warranties : "grants"
    product_serial_numbers ||--o{ warranties : "identifies"
    warranties ||--o{ warranty_claims : "claimed_via"
    sales ||--o{ deliveries : "dispatches"
    deliveries ||--o{ delivery_items : "carries"
    deliveries ||--o{ delivery_status_history : "logs"

    %% Cash & Expenses
    stores ||--o{ cash_registers : "operates"
    cash_registers ||--o{ cash_transactions : "records"
    stores ||--o{ expenses : "spends"
    expense_categories ||--o{ expenses : "categorizes"

    %% Sync & Notifications
    stores ||--o{ notifications : "alerts"
    devices ||--o{ sync_records : "synchronizes"
```

---

## 4. Database Schema Specification (All Modules)

### 4.1 Core & Security
- `stores`: `id UUID PK`, `name VARCHAR(200)`, `code VARCHAR(50) UNIQUE`, `currency VARCHAR(10)`, `phone VARCHAR(50)`, `address TEXT`, `created_at TIMESTAMP`.
- `users`: `id UUID PK`, `store_id UUID FK`, `username VARCHAR(100) UNIQUE`, `password_hash VARCHAR(255)`, `full_name VARCHAR(200)`, `phone VARCHAR(50)`, `active BOOLEAN`, `deleted_at TIMESTAMP`.
- `roles`: `id UUID PK`, `name VARCHAR(100) UNIQUE`, `description TEXT`, `is_system BOOLEAN`.
- `permissions`: `id UUID PK`, `name VARCHAR(100) UNIQUE`, `module VARCHAR(50)`, `description TEXT`.
- `user_roles`: `user_id UUID FK`, `role_id UUID FK`, `PRIMARY KEY (user_id, role_id)`.
- `role_permissions`: `role_id UUID FK`, `permission_id UUID FK`, `PRIMARY KEY (role_id, permission_id)`.
- `devices`: `id UUID PK`, `store_id UUID FK`, `device_uuid VARCHAR(100) UNIQUE`, `device_name VARCHAR(100)`, `device_type VARCHAR(50)`, `last_seen_at TIMESTAMP`.

### 4.2 Catalog & Products
- `categories`: `id UUID PK`, `store_id UUID FK`, `parent_id UUID FK NULL`, `name_ar VARCHAR(150)`, `name_fr VARCHAR(150)`, `name_en VARCHAR(150)`.
- `brands`: `id UUID PK`, `store_id UUID FK`, `name VARCHAR(100)`, `origin_country VARCHAR(100)`.
- `products`: `id UUID PK`, `store_id UUID FK`, `category_id UUID FK`, `brand_id UUID FK`, `sku VARCHAR(100) UNIQUE`, `barcode VARCHAR(100) INDEX`, `name_ar VARCHAR(255)`, `name_fr VARCHAR(255)`, `name_en VARCHAR(255)`, `product_type VARCHAR(50)`, `model_number VARCHAR(100)`, `purchase_cost NUMERIC(19,4)`, `retail_price NUMERIC(19,4)`, `wholesale_price NUMERIC(19,4)`, `discount_price NUMERIC(19,4)`, `tax_rate NUMERIC(5,2)`, `unit VARCHAR(50)`, `weight NUMERIC(10,2)`, `dimensions_cm VARCHAR(50)`, `color VARCHAR(50)`, `material VARCHAR(100)`, `is_serialized BOOLEAN`, `is_active BOOLEAN`, `deleted_at TIMESTAMP`.
- `product_images`: `id UUID PK`, `product_id UUID FK`, `image_url VARCHAR(500)`, `is_primary BOOLEAN`, `sort_order INT`.
- `product_variants`: `id UUID PK`, `product_id UUID FK`, `sku VARCHAR(100) UNIQUE`, `name VARCHAR(150)`, `attribute_values JSONB`, `price_override NUMERIC(19,4)`.
- `product_bundles`: `id UUID PK`, `bundle_product_id UUID FK UNIQUE`, `discount_rate NUMERIC(5,2)`.
- `product_bundle_items`: `id UUID PK`, `bundle_id UUID FK`, `product_id UUID FK`, `quantity INT`.
- `product_serial_numbers`: `id UUID PK`, `product_id UUID FK`, `serial_number VARCHAR(150) UNIQUE`, `status VARCHAR(50)`, `purchase_id UUID FK NULL`, `sale_id UUID FK NULL`, `customer_id UUID FK NULL`.

### 4.3 Warehouses & Inventory
- `warehouses`: `id UUID PK`, `store_id UUID FK`, `name VARCHAR(200)`, `location_type VARCHAR(50)`, `address TEXT`, `active BOOLEAN`.
- `warehouse_locations`: `id UUID PK`, `warehouse_id UUID FK`, `aisle VARCHAR(50)`, `rack VARCHAR(50)`, `shelf VARCHAR(50)`, `bin VARCHAR(50)`.
- `stock_movements`: `id UUID PK`, `store_id UUID FK`, `product_id UUID FK`, `warehouse_id UUID FK`, `location_id UUID FK NULL`, `movement_type VARCHAR(50)`, `quantity_change INT`, `unit_cost NUMERIC(19,4)`, `reference_type VARCHAR(50)`, `reference_id UUID NULL`, `created_by UUID FK`, `created_at TIMESTAMP`.
- `stock_balances`: `id UUID PK`, `product_id UUID FK`, `warehouse_id UUID FK`, `location_id UUID FK NULL`, `quantity_physical INT`, `quantity_reserved INT`, `quantity_available INT`, `updated_at TIMESTAMP`, `UNIQUE(product_id, warehouse_id, location_id)`.
- `stock_reservations`: `id UUID PK`, `product_id UUID FK`, `warehouse_id UUID FK`, `reference_type VARCHAR(50)`, `reference_id UUID`, `quantity INT`, `expires_at TIMESTAMP`.

### 4.4 Customers & CRM
- `customers`: `id UUID PK`, `store_id UUID FK`, `name VARCHAR(200)`, `phone1 VARCHAR(50) INDEX`, `phone2 VARCHAR(50)`, `address TEXT`, `city VARCHAR(100)`, `credit_limit NUMERIC(19,4)`, `current_balance NUMERIC(19,4)`, `notes TEXT`, `created_at TIMESTAMP`, `deleted_at TIMESTAMP`.
- `customer_transactions`: `id UUID PK`, `customer_id UUID FK`, `transaction_type VARCHAR(50)`, `amount NUMERIC(19,4)`, `balance_after NUMERIC(19,4)`, `reference_type VARCHAR(50)`, `reference_id UUID`, `notes TEXT`, `created_at TIMESTAMP`.

### 4.5 Suppliers, Purchases & AI Invoices
- `suppliers`: `id UUID PK`, `store_id UUID FK`, `name VARCHAR(200)`, `company_name VARCHAR(200)`, `tax_number VARCHAR(100)`, `phone VARCHAR(50)`, `email VARCHAR(100)`, `address TEXT`, `current_balance NUMERIC(19,4)`, `created_at TIMESTAMP`, `deleted_at TIMESTAMP`.
- `supplier_transactions`: `id UUID PK`, `supplier_id UUID FK`, `transaction_type VARCHAR(50)`, `amount NUMERIC(19,4)`, `balance_after NUMERIC(19,4)`, `reference_type VARCHAR(50)`, `reference_id UUID`, `created_at TIMESTAMP`.
- `supplier_product_aliases`: `id UUID PK`, `supplier_id UUID FK`, `supplier_reference VARCHAR(150)`, `product_id UUID FK`, `UNIQUE(supplier_id, supplier_reference)`.
- `purchase_orders`: `id UUID PK`, `store_id UUID FK`, `supplier_id UUID FK`, `po_number VARCHAR(100) UNIQUE`, `status VARCHAR(50)`, `total_amount NUMERIC(19,4)`, `expected_delivery_date DATE`.
- `purchase_order_items`: `id UUID PK`, `purchase_order_id UUID FK`, `product_id UUID FK`, `quantity INT`, `unit_cost NUMERIC(19,4)`.
- `purchases`: `id UUID PK`, `store_id UUID FK`, `supplier_id UUID FK`, `purchase_order_id UUID FK NULL`, `invoice_number VARCHAR(100)`, `invoice_date DATE`, `control_total NUMERIC(19,4)`, `calculated_total NUMERIC(19,4)`, `tax_total NUMERIC(19,4)`, `extra_costs NUMERIC(19,4)`, `paid_amount NUMERIC(19,4)`, `status VARCHAR(50)`, `idempotency_key VARCHAR(100) UNIQUE`, `created_by UUID FK`, `created_at TIMESTAMP`.
- `purchase_items`: `id UUID PK`, `purchase_id UUID FK`, `product_id UUID FK`, `quantity INT`, `unit_price NUMERIC(19,4)`, `discount NUMERIC(19,4)`, `tax_rate NUMERIC(5,2)`, `line_total NUMERIC(19,4)`, `landed_unit_cost NUMERIC(19,4)`.
- `purchase_payments`: `id UUID PK`, `purchase_id UUID FK`, `amount NUMERIC(19,4)`, `payment_method VARCHAR(50)`, `payment_date TIMESTAMP`, `cash_transaction_id UUID FK NULL`.
- `goods_receipts`: `id UUID PK`, `purchase_id UUID FK`, `receipt_number VARCHAR(100) UNIQUE`, `received_at TIMESTAMP`, `received_by UUID FK`.
- `goods_receipt_items`: `id UUID PK`, `goods_receipt_id UUID FK`, `product_id UUID FK`, `quantity_received INT`, `quantity_damaged INT`.
- `purchase_returns`: `id UUID PK`, `purchase_id UUID FK`, `return_number VARCHAR(100) UNIQUE`, `reason TEXT`, `total_refund NUMERIC(19,4)`.
- `purchase_return_items`: `id UUID PK`, `purchase_return_id UUID FK`, `product_id UUID FK`, `quantity INT`, `unit_refund NUMERIC(19,4)`.
- `supplier_credit_notes`: `id UUID PK`, `supplier_id UUID FK`, `purchase_return_id UUID FK NULL`, `amount NUMERIC(19,4)`, `balance_applied NUMERIC(19,4)`.
- `purchase_attachments`: `id UUID PK`, `purchase_id UUID FK`, `file_url VARCHAR(500)`, `file_name VARCHAR(255)`, `file_sha256 VARCHAR(64)`.
- `invoice_scans`: `id UUID PK`, `supplier_id UUID FK NULL`, `file_url VARCHAR(500)`, `image_sha256 VARCHAR(64) UNIQUE`, `status VARCHAR(50)`, `raw_ai_json JSONB`, `model_name VARCHAR(100)`, `confidence_summary NUMERIC(5,2)`, `converted_purchase_id UUID FK NULL`, `created_by UUID FK`, `created_at TIMESTAMP`.
- `invoice_scan_corrections`: `id UUID PK`, `scan_id UUID FK`, `field_name VARCHAR(100)`, `ai_value TEXT`, `final_value TEXT`, `user_id UUID FK`.

### 4.6 Sales & POS
- `sales`: `id UUID PK`, `store_id UUID FK`, `customer_id UUID FK NULL`, `invoice_number VARCHAR(100) UNIQUE`, `status VARCHAR(50)`, `subtotal NUMERIC(19,4)`, `tax_total NUMERIC(19,4)`, `discount_total NUMERIC(19,4)`, `delivery_fee NUMERIC(19,4)`, `grand_total NUMERIC(19,4)`, `paid_amount NUMERIC(19,4)`, `change_amount NUMERIC(19,4)`, `payment_status VARCHAR(50)`, `idempotency_key VARCHAR(100) UNIQUE`, `created_by UUID FK`, `created_at TIMESTAMP`.
- `sale_items`: `id UUID PK`, `sale_id UUID FK`, `product_id UUID FK`, `quantity INT`, `unit_price NUMERIC(19,4)`, `discount NUMERIC(19,4)`, `tax_rate NUMERIC(5,2)`, `line_total NUMERIC(19,4)`, `sale_price_snapshot NUMERIC(19,4)`, `purchase_cost_snapshot NUMERIC(19,4)`.
- `sale_payments`: `id UUID PK`, `sale_id UUID FK`, `amount NUMERIC(19,4)`, `payment_method VARCHAR(50)`, `reference_number VARCHAR(100)`, `created_at TIMESTAMP`.
- `returns`: `id UUID PK`, `sale_id UUID FK`, `return_number VARCHAR(100) UNIQUE`, `total_refund NUMERIC(19,4)`, `refund_method VARCHAR(50)`, `reason TEXT`, `created_by UUID FK`.
- `return_items`: `id UUID PK`, `return_id UUID FK`, `sale_item_id UUID FK`, `quantity INT`, `refund_amount NUMERIC(19,4)`.

### 4.7 Installment Plans
- `installment_plans`: `id UUID PK`, `sale_id UUID FK UNIQUE`, `customer_id UUID FK`, `total_amount NUMERIC(19,4)`, `down_payment NUMERIC(19,4)`, `remaining_amount NUMERIC(19,4)`, `number_of_installments INT`, `frequency VARCHAR(50)`, `first_due_date DATE`, `status VARCHAR(50)`.
- `installments`: `id UUID PK`, `plan_id UUID FK`, `installment_number INT`, `due_date DATE`, `amount_due NUMERIC(19,4)`, `amount_paid NUMERIC(19,4)`, `status VARCHAR(50)`.
- `installment_payments`: `id UUID PK`, `installment_id UUID FK`, `amount NUMERIC(19,4)`, `payment_date TIMESTAMP`, `received_by UUID FK`, `cash_transaction_id UUID FK NULL`.

### 4.8 Warranties & Delivery
- `warranties`: `id UUID PK`, `sale_id UUID FK`, `product_id UUID FK`, `serial_id UUID FK NULL`, `customer_id UUID FK`, `start_date DATE`, `end_date DATE`, `duration_months INT`, `status VARCHAR(50)`, `terms TEXT`.
- `warranty_claims`: `id UUID PK`, `warranty_id UUID FK`, `claim_number VARCHAR(100) UNIQUE`, `issue_description TEXT`, `status VARCHAR(50)`, `repair_cost NUMERIC(19,4)`, `received_at TIMESTAMP`, `resolved_at TIMESTAMP`.
- `deliveries`: `id UUID PK`, `sale_id UUID FK`, `customer_id UUID FK`, `delivery_number VARCHAR(100) UNIQUE`, `driver_name VARCHAR(150)`, `driver_phone VARCHAR(50)`, `vehicle_info VARCHAR(150)`, `delivery_address TEXT`, `status VARCHAR(50)`, `delivery_fee NUMERIC(19,4)`, `scheduled_date DATE`, `delivered_at TIMESTAMP`, `recipient_name VARCHAR(150)`, `proof_signature_url VARCHAR(500)`.
- `delivery_items`: `id UUID PK`, `delivery_id UUID FK`, `sale_item_id UUID FK`, `quantity INT`.
- `delivery_status_history`: `id UUID PK`, `delivery_id UUID FK`, `status VARCHAR(50)`, `notes TEXT`, `updated_by UUID FK`, `created_at TIMESTAMP`.

### 4.9 Cash Registers, Expenses & Audit
- `cash_registers`: `id UUID PK`, `store_id UUID FK`, `opened_by UUID FK`, `closed_by UUID FK NULL`, `opening_balance NUMERIC(19,4)`, `closing_balance_actual NUMERIC(19,4)`, `closing_balance_expected NUMERIC(19,4)`, `status VARCHAR(50)`, `opened_at TIMESTAMP`, `closed_at TIMESTAMP`.
- `cash_transactions`: `id UUID PK`, `cash_register_id UUID FK`, `transaction_type VARCHAR(50)`, `amount NUMERIC(19,4)`, `reference_type VARCHAR(50)`, `reference_id UUID`, `notes TEXT`, `created_at TIMESTAMP`.
- `expense_categories`: `id UUID PK`, `store_id UUID FK`, `name VARCHAR(150)`.
- `expenses`: `id UUID PK`, `store_id UUID FK`, `category_id UUID FK`, `amount NUMERIC(19,4)`, `expense_date DATE`, `description TEXT`, `paid_by UUID FK`.
- `notifications`: `id UUID PK`, `store_id UUID FK`, `type VARCHAR(50)`, `title VARCHAR(200)`, `message TEXT`, `is_read BOOLEAN`, `created_at TIMESTAMP`.
- `audit_logs`: `id UUID PK`, `store_id UUID`, `user_id UUID NULL`, `device_id UUID NULL`, `action VARCHAR(100)`, `entity_type VARCHAR(100)`, `entity_id UUID NULL`, `old_value TEXT`, `new_value TEXT`, `ip_address VARCHAR(50)`, `created_at TIMESTAMP`.
- `sync_records`: `id UUID PK`, `device_id UUID FK`, `entity_type VARCHAR(100)`, `entity_id UUID`, `client_operation VARCHAR(50)`, `sync_status VARCHAR(50)`, `conflict_details TEXT`, `synchronized_at TIMESTAMP`.
