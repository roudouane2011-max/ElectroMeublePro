# Mobile Backend Audit (Stage 0)

| Item | Status | Reference | Notes |
|:---|:---|:---|:---|
| Login and token handling | EXISTS | AuthController.java:24 | JWT access + refresh tokens |
| Token refresh | EXISTS | AuthController.java:30 | POST /api/v1/auth/refresh |
| Current user + permissions | PARTIAL | AuthController.java:50 | GET /me missing roles, permissions list, enabled modules |
| Dashboard KPIs | EXISTS | ReportController.java:27 | GET /reports/dashboard + /credit-contracts/dashboard-stats |
| Product search with warehouse stock | PARTIAL | ProductController.java:36 | Has aggregate stock; missing per-warehouse breakdown |
| Cost/profit filtered by permission | MISSING | ProductDtos.java:82 | purchasePrice exposed in ProductResponse to all callers |
| Customers + balances | EXISTS | CustomerController.java:30 | GET /customers with creditBalance & creditLimit |
| Sales / orders lists | EXISTS | SaleController.java:47 | GET /sales with pagination, customer & status filters |
| Installments overdue | EXISTS | InstallmentController.java:43 | GET /installments/overdue |
| Cash register | EXISTS | CashRegisterController.java:39 | GET /cash/register/current & movements |
| Notifications / alerts | MISSING | V2__products_inventory.sql:262 | DB table exists, no entity/repository/API |
| Approvals (discount, stock, price) | MISSING | N/A | Only credit contract approval exists; no generic approval API |
| Device pairing & revocation | PARTIAL | DeviceController.java:27 | Basic POS CRUD; QR payload & one-time code missing |
| updated_at & deletion markers | PARTIAL | V3__customers_suppliers_sales.sql:196 | Present on products/sales/customers; missing on installments/stock |
| Incremental sync (changes since) | MISSING | SyncController.java:36 | /sync/pull is POS-only, no deletion markers, no pagination |
| Server binds to LAN & firewall | PARTIAL | application.yml:32 | Binds 0.0.0.0 by default; missing explicit config & firewall notes |
| Health + version endpoint | PARTIAL | application.yml:55 | /actuator/health exists; dedicated /api/v1/version missing |
| OpenAPI documentation | EXISTS | pom.xml:89 | /swagger-ui.html and /api-docs available |
| Existing tests | EXISTS | src/test/java/ | Unit and integration test suites present |

## Prioritized Backend Work for Stage 1
1. **Device Pairing & Auth**: QR pairing payload (`serverUrl` + one-time code), device register/revoke, enrich `GET /api/v1/auth/me` with roles/permissions/modules, enforce device ID header audit.
2. **Version & Network**: Dedicated `GET /api/v1/version` compatibility endpoint, bind `server.address: 0.0.0.0`, firewall documentation.
3. **Incremental Sync Engine**: `GET /api/v1/sync/changes?since=` with deletion markers, pagination, and permission filtering (stripping cost/profit from sales roles).
4. **Per-Warehouse Stock in Product Lookup**: Enrich product/scan response with per-warehouse and showroom quantities.
5. **Approvals & Alerts System**: Endpoints for pending approvals (discounts, adjustments, price changes) and notification alerts.
