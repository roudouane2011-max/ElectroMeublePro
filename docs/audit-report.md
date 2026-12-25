# ElectroMeublePro — Comprehensive Architecture & Security Audit Report

**Audit Target:** ElectroMeublePro (Desktop JavaFX + Local Spring Boot Backend + PostgreSQL DB)  
**Date:** 2026-10-03  
**Stage:** Stage 0 — Discovery & Hardening Audit (No Code Changes)  
**Status Legend:**
- **OK**: Implemented according to requirements and domain rules.
- **PARTIAL**: Partially implemented; lacks edge cases, persistence, or end-to-end sync.
- **MISSING**: Completely absent in service/database/UI layer.
- **WRONG**: Implemented incorrectly, violates domain invariants, introduces financial desync or data loss.

---

## A. Inventory

| Item | Status | File & Class References | Risk Note |
| :--- | :---: | :--- | :--- |
| **StockBalance vs stock_movements update** | **PARTIAL** | `backend/src/main/java/com/electrofurniture/retail/inventory/service/InventoryService.java` (`recordMovement`, `updateBalanceWithLock`)<br>`backend/src/main/java/com/electrofurniture/retail/inventory/model/StockBalance.java` | Both are updated inside the same `@Transactional` method, but `StockBalance` is a separate row modified with locks rather than derived from movements; `location` parameter is ignored during balance updates, causing multi-location desync. |
| **Stock Reconciliation Check** | **MISSING** | `backend/src/main/java/com/electrofurniture/retail/inventory/service/InventoryService.java` | No reconciliation job or audit query exists to verify whether `sum(stock_movements.quantity) == StockBalance.quantityOnHand`. |
| **Movement Types Present vs Needed** | **PARTIAL** | `backend/src/main/resources/db/migration/V2__products_inventory.sql` (line 69)<br>`backend/src/main/java/com/electrofurniture/retail/inventory/model/StockMovement.java` | DB constraint permits `PURCHASE, SALE, RETURN_IN, RETURN_OUT, DAMAGE, ADJUSTMENT, TRANSFER_IN, TRANSFER_OUT, RESERVATION, RESERVATION_RELEASE, OPENING`. However, `InventoryService` only processes `SALE`, `PURCHASE`, `ADJUSTMENT`, and `TRANSFER`; `RETURN_IN/OUT`, `DAMAGE`, and `RESERVATION` are entirely unhandled in business logic. |
| **Low-Stock Threshold per Product vs Global Fallback** | **WRONG** | `backend/src/main/java/com/electrofurniture/retail/inventory/controller/InventoryController.java` (line 47)<br>`backend/src/main/java/com/electrofurniture/retail/products/model/Product.java` | `Product` entity has NO `minStock` / `reorderPoint` column or attribute; threshold is hardcoded as `@RequestParam(defaultValue = "5")` in `InventoryController`, preventing per-product reorder levels. |
| **Serial Numbers: DB Uniqueness & Lifecycle** | **PARTIAL** | `backend/src/main/resources/db/migration/V2__products_inventory.sql` (`product_serial_numbers`)<br>`backend/src/main/java/com/electrofurniture/retail/products/model/ProductSerialNumber.java`<br>`backend/src/main/java/com/electrofurniture/retail/sales/service/SaleService.java` (`createSale`) | DB enforces uniqueness `idx_serial_numbers_unique` and statuses `IN_STOCK, SOLD, RETURNED, DAMAGED, RESERVED`. However, if a product is configured with `hasSerialNumber=true` and a sale is finalized without passing a serial number, the backend allows the sale without error, bypassing serial tracking. |
| **Serial Numbers: Receiving & Double-Sale Prevention** | **PARTIAL** | `backend/src/main/java/com/electrofurniture/retail/purchases/service/PurchaseService.java` (`confirmPurchaseOrder`)<br>`backend/src/main/java/com/electrofurniture/retail/sales/service/SaleService.java` | Receiving captures serials optionally; if omitted, `PurchaseService` only logs a warning. If a serial is provided at sale, `SaleService` validates status `IN_STOCK` and transitions to `SOLD` (preventing double sale), but missing serials remain untracked. |
| **Negative Stock Prevention & Store Setting** | **PARTIAL** | `backend/src/main/java/com/electrofurniture/retail/inventory/service/InventoryService.java` (lines 88–92) | Prevented via hardcoded check throwing `ValidationException("Insufficient stock...")` unless caller has `STOCK_ALLOW_NEGATIVE` authority. There is no store-level configurable setting in `system_settings`. |

---

## B. Product Wizard

| Item | Status | File & Class References | Risk Note |
| :--- | :---: | :--- | :--- |
| **Wizard Steps & Server Validations** | **PARTIAL** | `desktop/src/main/java/com/electrofurniture/desktop/ui/products/ProductWizardDialog.java`<br>`backend/src/main/java/com/electrofurniture/retail/products/service/ProductService.java` (`createProduct`)<br>`backend/src/main/java/com/electrofurniture/retail/products/dto/CreateProductRequest.java` | 6 wizard steps (Identity, Pricing, Specs, Inventory/Storage, Warranty/Compliance, Review). Server validates `@NotBlank sku`, `@NotBlank nameAr`, `@NotNull purchasePrice >= 0`, `@NotNull retailPrice >= 0`. Server DOES NOT validate wholesale price, discount price, dimensions, or warranty months. |
| **Wizard Initial Stock Atomicity** | **WRONG** | `desktop/src/main/java/com/electrofurniture/desktop/ui/products/ProductWizardDialog.java` (`finishWizard`) | Step 4 initial stock is NOT created atomically with the product: UI saves product via `POST /api/v1/products`, then triggers a second asynchronous REST call to `POST /api/v1/stock/adjust`. If step 2 fails, orphaned stock or inconsistent state occurs. |
| **Product Variants (Color, Size, Material, Config)** | **MISSING** | `backend/src/main/java/com/electrofurniture/retail/products/model/Product.java`<br>`desktop/src/main/java/com/electrofurniture/desktop/ui/products/ProductWizardDialog.java` | The entity only contains flat fields (`color`, `material`, dimensions, `numPieces`); there is no variant model, matrix, or distinct SKU/inventory tracking per variant combination. |
| **SKU Auto-Generation Collision Safety** | **WRONG** | `desktop/src/main/java/com/electrofurniture/desktop/ui/products/ProductWizardDialog.java` (`generateAutomaticSku`) | Uses client-side `(int)(Math.random() * 8999 + 1000)` (9,000 combinations per category prefix), creating severe collision probability in production without server-side sequence generation. |
| **Barcode Duplicate Check on Server** | **OK** | `backend/src/main/java/com/electrofurniture/retail/products/service/ProductService.java`<br>`backend/src/main/resources/db/migration/V2__products_inventory.sql` | Enforced at DB level with `idx_products_barcode` unique index, and server checks `productRepository.findByBarcode(barcode)` returning HTTP 409 `ConflictException`. (Client UI check uses a hardcoded demo map, but server strictly protects DB). |
| **Quick-Add Path** | **MISSING** | `desktop/src/main/java/com/electrofurniture/desktop/ui/products/ProductsController.java`<br>`desktop/src/main/java/com/electrofurniture/desktop/ui/pos/PosController.java` | Creating a product requires completing all 6 wizard steps; no 3-field quick-add modal exists for cashier/warehouse speed. |
| **Behavior When Backend Unreachable** | **WRONG** | `desktop/src/main/java/com/electrofurniture/desktop/ui/products/ProductWizardDialog.java` (lines 538–547) | On network error at Step 6, shows a generic error alert and leaves wizard in limbo; does not cache drafts or queue offline creations. |
| **Default Image Logic ("Automatic Standard Image")** | **WRONG** | `desktop/src/main/java/com/electrofurniture/desktop/ui/products/ProductWizardDialog.java` (`getStandardPlaceholderImage`) | Inspects product name for hardcoded keywords (`غسالة`, `ثلاجة`, `صالون`, `طاولة`) and assigns bundled PNGs (`washer_lg.png`, `tv_65.png`, `sofa_grey.png`), falling back to `logo.png`. Does not use a clean neutral SVG/placeholder. |

---

## C. Promotions and Discounts

| Item | Status | File & Class References | Risk Note |
| :--- | :---: | :--- | :--- |
| **Product Promo Fields** | **MISSING** | `backend/src/main/java/com/electrofurniture/retail/products/model/Product.java`<br>`backend/src/main/resources/db/migration/V2__products_inventory.sql` | The entity only has `discountPrice` (BigDecimal). It has NO `promo_start`, `promo_end`, `promo_active`, or `promo_created_by` fields. |
| **Server-Side Promo Validity Decision** | **WRONG** | `desktop/src/main/java/com/electrofurniture/desktop/ui/pos/CartItem.java`<br>`backend/src/main/java/com/electrofurniture/retail/sales/service/SaleService.java` | The UI/CartItem decides whether a discount exists simply by checking `product.getDiscountPrice() != null`; server accepts whatever `unitPrice` or `discountAmount` is sent in `SaleItemRequest` without checking promotional validity. |
| **Server Validation: Promo vs Cost & Negative Values** | **MISSING** | `backend/src/main/java/com/electrofurniture/retail/products/service/ProductService.java` | No validation exists on `discountPrice` in `ProductService` or `UpdateProductRequest`: allows negative numbers, discount prices higher than retail, and prices below cost without alert or manager permission. |
| **Discount Text & Locale-Aware Computation** | **WRONG** | `desktop/src/main/java/com/electrofurniture/desktop/ui/pos/PosController.java`<br>`desktop/src/main/java/com/electrofurniture/desktop/ui/pos/ProductCard.java` | Discount percentages and savings use hardcoded Arabic and English strings (e.g. `"وفر "`, `"% خصم"`, `"🔥 تخفيض"`) and unlocalized string concatenations, with emoji embedded in UI labels. |
| **POS Quick Discount Buttons (5/10/15%) & Custom Amount** | **PARTIAL** | `desktop/src/main/java/com/electrofurniture/desktop/ui/pos/PosController.java` (`btnDiscount5`, `btnDiscount10`, `btnDiscount15`, `txtDiscountCustom`) | Implemented in POS UI, but limits are purely client-side; no server-side role limit or manager authorization is validated. |
| **Below-Cost / Minimum Margin Protection** | **MISSING** | `backend/src/main/java/com/electrofurniture/retail/sales/service/SaleService.java` | Cashier can sell items below purchase/cost price; server does not verify line item margins or invoice discounts against cost price. |
| **Order of Application (Promo, Line, Invoice, Cash)** | **MISSING** | `desktop/src/main/java/com/electrofurniture/desktop/ui/pos/PosController.java`<br>`backend/src/main/java/com/electrofurniture/retail/sales/service/SaleService.java` | Undefined and undocumented. POS applies quick percentage discount to the cart total, but discounts are not structured in a deterministic pipeline. |
| **Invoice-Level Discount Allocation Across Lines** | **WRONG (CRITICAL)** | `desktop/src/main/java/com/electrofurniture/desktop/ui/pos/CheckoutDialogController.java` (lines 352–386)<br>`backend/src/main/java/com/electrofurniture/retail/sales/dto/CreateSaleRequest.java` | **Major Bug Uncovered**: In POS checkout, `CheckoutDialogController` accepts `totalDiscount`, but `CreateSaleRequest` does not receive line discounts from POS total discount. As a result, the discount entered in POS is completely dropped and saved as `0.00` on the server! Line items receive zero allocated discount, corrupting partial return refunds and margins. |
| **Discount Written to Audit Log** | **MISSING** | `backend/src/main/java/com/electrofurniture/retail/sales/service/SaleService.java` | Discounts applied at line or invoice level are not recorded in `audit_logs`. |

---

## D. Installments and Credit

| Item | Status | File & Class References | Risk Note |
| :--- | :---: | :--- | :--- |
| **Installment Counts & Down Payment Rules** | **PARTIAL** | `desktop/src/main/java/com/electrofurniture/desktop/ui/pos/CheckoutDialogController.java` (line 122)<br>`backend/src/main/java/com/electrofurniture/retail/installments/service/CreditContractService.java` | Installment counts `[3, 6, 9, 12, 18, 24]` are hardcoded in JavaFX UI. Backend accepts any `numInstallments > 0`. Minimum down payment percentage is not enforced by backend. |
| **Schedule Sum Equals Financed Amount Exactly** | **OK** | `backend/src/main/java/com/electrofurniture/retail/installments/service/CreditContractService.java` (lines 142–158) | Uses `baseMonthly = financedAmount.divide(num, 2, HALF_UP)`. Last installment absorbs rounding remainder (`baseMonthly.add(lastAdjustment)`), ensuring `sum(installments) == financedAmount` down to centime. |
| **Due-Date Month-End Logic (Feb, 30/31)** | **OK** | `backend/src/main/java/com/electrofurniture/retail/installments/service/CreditContractService.java` (line 155) | Uses `startDate.plusMonths(index)`, which correctly adheres to `java.time.LocalDate` month-end truncation rules (e.g. Jan 31 -> Feb 28/29 -> Mar 31). |
| **Payment Allocation & Append-Only Record** | **WRONG (ARCHITECTURAL DESYNC)** | `backend/src/main/java/com/electrofurniture/retail/installments/service/CreditContractService.java` (`recordPayment`)<br>`backend/src/main/java/com/electrofurniture/retail/installments/service/InstallmentService.java` (`recordPayment`) | Two conflicting installment services exist! `CreditContractService.recordPayment` inserts into `credit_payments` and updates `contract.remainingBalance`, but NEVER updates or allocates funds to `Installment` rows (`InstallmentRepository`). `InstallmentService` modifies individual installment rows directly without FIFO spillover for over-payments. |
| **Early Full Settlement** | **PARTIAL** | `backend/src/main/java/com/electrofurniture/desktop/ui/installments/EarlySettlementDialog.java`<br>`backend/src/main/java/com/electrofurniture/retail/installments/service/CreditContractService.java` (`earlySettlement`) | Early settlement accepts an arbitrary manual `discountAmount` from UI rather than a configured discount percentage; checks `CREDIT_PAYMENT` permission, audits to `recordAudit`, and logs to customer ledger, but lacks role limit caps. |
| **Interest & Fee Configuration** | **PARTIAL** | `backend/src/main/java/com/electrofurniture/retail/installments/service/CreditContractService.java` (lines 115–124) | Contract supports `pricingRule`: `PERCENTAGE_INCREASE` (default 10%) or `FIXED_INCREASE`. However, there is no global system toggle (off by default) to guarantee strict zero-interest compliance across the system. |
| **Customer Credit Limit & Overdue Status** | **OK** | `backend/src/main/java/com/electrofurniture/retail/installments/service/CreditContractService.java` (lines 80–91)<br>`backend/src/main/java/com/electrofurniture/retail/customers/model/Customer.java` | Validates `currentDebt + financedAmount <= creditLimit` unless overridden with manager permission; recalculates overdue contracts via `updateOverdueContracts`. |
| **Stock Deduction, Invoice, & Contract Atomicity** | **OK** | `backend/src/main/java/com/electrofurniture/retail/sales/service/SaleService.java` (`createSale`) | In `createSale`, sale creation, line item persistence, stock balance deduction via `inventoryService.recordMovement`, and credit contract creation via `creditContractService.createContract` are executed inside a single `@Transactional` boundary. |

---

## E. Cross-Cutting

| Item | Status | File & Class References | Risk Note |
| :--- | :---: | :--- | :--- |
| **Audit Log Coverage** | **PARTIAL** | `backend/src/main/java/com/electrofurniture/retail/audit/service/AuditLogService.java`<br>`backend/src/main/java/com/electrofurniture/retail/installments/service/CreditContractService.java`<br>`backend/src/main/java/com/electrofurniture/retail/products/service/ProductService.java` | `recordAudit` is called in `CreditContractService` (payments, settlement, default). It is completely MISSING in `ProductService` (price updates, promo changes), `SaleService` (discounts), and `InventoryService` (manual stock adjustments). |
| **Service-Layer Permission Enforcement** | **PARTIAL** | `backend/src/main/java/com/electrofurniture/retail/products/controller/ProductController.java`<br>`backend/src/main/java/com/electrofurniture/retail/sales/service/SaleService.java` | Permissions like `PRODUCT_DELETE`, `CREDIT_PAYMENT` are enforced via `@PreAuthorize` on controllers. However, cost price field visibility, discount limits, and stock negative balance allowances are not validated in service domain methods. |
| **Existing Automated Tests** | **PARTIAL** | `backend/src/test/java/com/electrofurniture/retail/*`<br>`desktop/src/test/java/com/electrofurniture/desktop/DesktopAppTest.java` | 10 integration/unit tests in backend (`AuthIntegrationTest`, `CreditContractServiceTest`, `InventoryIntegrationTest`, `ProductIntegrationTest`, `PurchaseIntegrationTest`, `FinancialReportsIntegrationTest`, `SaleIntegrationTest`, `SystemSyncIntegrationTest`, `UserIntegrationTest`, `WarrantyDeliveryIntegrationTest`) and 1 in desktop. Tests cover standard happy paths, but zero tests exist for promo validity dates, discount below cost, multi-location stock movements, or installment FIFO payment allocation. |

---

## Prioritized Fix List

### Priority 0: Data-Corrupting & Financial Invariants (Immediate Fix)
1. **POS Checkout Discount Drop (Fix Lost Discounts)**
   - **Issue:** Invoice discount entered in POS `CheckoutDialogController` is omitted from `CreateSaleRequest`, saving sale with `0.00` discount on server.
   - **Effort:** **S** (Small) — Pass `discountAmount` from POS checkout to backend and allocate proportionally across lines.
2. **Installment Schedule & Payment Desync (Dual Service Conflict)**
   - **Issue:** `CreditContractService.recordPayment` updates contract total balance but never updates `Installment` schedule rows, while `InstallmentService` updates rows without FIFO overpayment handling.
   - **Effort:** **M** (Medium) — Unify installment payment handling in `CreditContractService`, adding append-only `credit_payments` records and FIFO allocation to `Installment` records.
3. **Below-Cost POS Discount & Price Overrides**
   - **Issue:** Backend accepts any sale price or discount without verifying if `finalPrice < costPrice`.
   - **Effort:** **S** (Small) — Add server-side check in `SaleService` validating that discounted line items do not fall below purchase cost without manager privilege.
4. **Serial Number Sale Bypass**
   - **Issue:** Serialized products can be sold without providing a serial number, allowing uninspected inventory depletions.
   - **Effort:** **S** (Small) — Validate in `SaleService` that serialized products require an active `IN_STOCK` serial.

---

### Priority 1: Business-Rule Gaps & Policy Enforcement
1. **Promotions Model & Server-Side Validity (Stage 1)**
   - **Issue:** Only flat `discountPrice` on `Product`. No start/end dates, no active flag, UI decides promo validity.
   - **Effort:** **M** (Medium) — Add `promo_start`, `promo_end`, `promo_active`, `promo_created_by`, server-side evaluation in `ProductService` & `SaleService`, and audit logging.
2. **POS Discount Policy & Manager Approval (Stage 2)**
   - **Issue:** No maximum discount % per role, no PIN/manager override threshold, no structured order of application.
   - **Effort:** **M** (Medium) — Add system settings (`pos.discount.max_cashier_percent`, `pos.discount.require_manager_threshold`), enforce in `SaleService`, and record to audit log.
3. **Configurable Installment & Down Payment Rules (Stage 3)**
   - **Issue:** Hardcoded installment counts in UI, no server-enforced minimum down payment %, fees toggle missing.
   - **Effort:** **M** (Medium) — Move installment plans, min down payment, and early settlement discount to `SystemSetting`, add strict zero-interest default.
4. **Stock Reconciliation Command & Missing Movement Types (Stage 4)**
   - **Issue:** `StockBalance` is updated separately from `stock_movements` without reconcile mechanism; `RETURN_IN`, `DAMAGE`, `RESERVATION` unhandled.
   - **Effort:** **M** (Medium) — Implement stock reconciliation report (`/api/v1/stock/reconcile`) and support full movement lifecycle.

---

### Priority 2: UX, Consistency & Product Wizard Polish
1. **Collision-Safe SKU Generation & Server Barcode Validation**
   - **Issue:** Client generates random 4-digit numbers for SKUs.
   - **Effort:** **S** (Small) — Implement server-side sequential/UUID-based SKU generator.
2. **Internationalization & Emoji Elimination in Tables/Badges**
   - **Issue:** Hardcoded Arabic/English strings and emoji in POS cards and tables.
   - **Effort:** **M** (Medium) — Move all strings to `messages_*.properties`, replace emoji with JavaFX CSS badges.
3. **Furniture Variant Structure (Color, Size, Material)**
   - **Issue:** Products have flat fields instead of variants.
   - **Effort:** **L** (Large) — Introduce variant matrix in wizard with unique SKUs and stock tracking.
4. **Quick-Add Product Path**
   - **Issue:** Adding simple items requires walking all 6 wizard steps.
   - **Effort:** **S** (Small) — Add a lightweight 4-field quick-add modal (Name, Category, Purchase Price, Retail Price).
