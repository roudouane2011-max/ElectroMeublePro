# ElectroFurniture — Design Decisions

## DD-001: Java Version
- **Decision:** Use Java 25 LTS (Eclipse Adoptium / Temurin 25.0.4.1+1-hotspot).
- **Rationale:** Strict project specification requirement. Confirmed working and installed on system.

## DD-002: Database Connection & Instance
- **Decision:** Use PostgreSQL instance `postgresql-quincaillerie` on port `5432`, database `electrofurniture`, user `quincaillerie_app`.
- **Rationale:** The local PostgreSQL service is running on port 5432. The database `electrofurniture` has been initialized clean for this project to ensure 100% data and schema isolation from any previous projects.

## DD-003: Stock Movement Invariant & Single Source of Truth
- **Decision:** `stock_movements` is the definitive source of truth. `stock_balances` serves as an atomically maintained summary table updated exclusively in the same database transaction as the movement.
- **Rationale:** Real-time point of sale requires fast balance queries, but financial and audit integrity requires an append-only ledger. Direct modifications to `stock_balances` without an associated `stock_movement` are strictly forbidden.

## DD-004: Sequence-Backed Invoice Numbering
- **Decision:** Invoice numbers are generated using a PostgreSQL sequence (`INV-{YEAR}-{000000}`) only when a sale transitions to `CONFIRMED`.
- **Rationale:** Drafts do not consume invoice numbers. Gaps are prevented, and concurrent sales cannot generate colliding numbers.

## DD-005: Financial Precision
- **Decision:** All monetary fields use `NUMERIC(19,4)` in PostgreSQL and `BigDecimal` with `RoundingMode.HALF_UP` in Java.
- **Rationale:** Avoid IEEE 754 floating-point rounding inaccuracies in tax, discount, and installment calculations.

## DD-006: Local File Storage
- **Decision:** Uploaded invoice attachments and product photos are saved to local filesystem (`./storage`), with relative URLs recorded in PostgreSQL.
- **Rationale:** The application is self-hosted on the store local server. An abstraction interface (`StorageService`) allows seamless migration to S3/MinIO in the future.

## DD-007: AI Invoice Scan Architecture
- **Decision:** AI invoice extraction is executed purely on the backend. The API key is stored strictly in server environment variables. Results are saved as `DRAFT` requiring explicit human review and validation before conversion to a purchase.
- **Rationale:** Never trust AI output with inventory or finances automatically. Keep secrets off desktop/mobile clients.

## DD-008: Soft Deletes & Auditing
- **Decision:** Master entities (`products`, `customers`, `suppliers`, `users`) utilize `deleted_at` and `deleted_by`. Transactional ledgers (`stock_movements`, `sale_items`, `audit_logs`) are append-only and cannot be deleted.
- **Rationale:** Regulatory compliance, historical profit preservation, and audit traceability.

## DD-009: Idempotency Protection
- **Decision:** `idempotency_key` unique constraints on `sales` and `purchases`.
- **Rationale:** Network retries from desktop or mobile devices must never produce duplicate invoices or double-charge stock.

## DD-010: Backend RBAC Enforcement
- **Decision:** Authorization rules are enforced at both controller and service layers using Spring Security annotations and domain checks.
- **Rationale:** Even if client-side validation is bypassed or modified, the backend prevents unauthorized operations.

## DD-011: Currency Formatting
- **Decision:** Primary currency `DZD` (Algerian Dinar) rendered as `185,500 DA`.
- **Rationale:** Matches local business expectations while retaining ISO codes in the database.

## DD-012: Internationalization (i18n)
- **Decision:** Full tri-lingual support (Arabic, French, English) via UTF-8 resource bundles in `i18n/messages_*.properties`.
- **Rationale:** Arabic RTL as primary store language, French and English supported without hardcoding UI or API strings.

## DD-013: Negative Stock Prohibition
- **Decision:** Negative physical stock is blocked by default. Overriding requires an explicit store configuration flag and `ALLOW_NEGATIVE_STOCK` permission.
- **Rationale:** Ensures inventory integrity and accurate cost accounting.
