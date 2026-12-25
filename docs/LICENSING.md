# ElectroFurniture — Licensing Architecture (Phase 0)

## Overview

ElectroFurniture does NOT implement its own licensing system.
It integrates with the existing DeveloperCenter (shared with QuincailleriePro).

## Product Code
This product's identifier: ELECTRO_FURNITURE
QuincailleriePro uses:         QUINCAILLERIE_PRO

## Activation Flow

`
Desktop App (ElectroFurniture)
  1. On first launch: show activation screen
  2. User enters activation code
  3. App sends POST to License Server:
     {
       "licenseKey": "XXXX-XXXX-XXXX-XXXX",
       "productCode": "ELECTRO_FURNITURE",
       "installationId": "<UUID generated once, stored locally>",
       "deviceId": "<hardware fingerprint>",
       "deviceName": "<hostname>",
       "platform": "DESKTOP_JAVA"
     }
  4. License Server responds:
     - 200 OK: { "token": "<signed JWT>", "plan": "PRO", "expiresAt": "..." }
     - 400/403: activation failed (wrong product, used key, wrong device)
  5. App stores signed token locally (encrypted)
  6. On each launch: verify token signature with embedded public key
  7. Periodic re-validation: every 30 days (grace period: 7 days offline)
`

## License Server Requirements (Changes Needed — To-Do List)

The following changes are needed on the DeveloperCenter server to support this product.
These are NOT implemented in this task. They must be done separately on the License Server.

TODO-L01: Add product_code column to license_keys table (if not already a multi-product table)
TODO-L02: Add "ELECTRO_FURNITURE" to products table in DeveloperCenter
TODO-L03: Add product selector in DeveloperCenter admin UI when generating keys
TODO-L04: Ensure backward compatibility: existing QUINCAILLERIE_PRO keys must still work
TODO-L05: Activation endpoint must validate that key's product_code matches request's product_code
TODO-L06: Return device list per product in DeveloperCenter UI

## License Server Endpoints (Contract)

POST /api/v1/licensing/activate
Request:
  {
    "licenseKey": "string",
    "productCode": "string",
    "installationId": "string (UUID)",
    "deviceId": "string",
    "deviceName": "string",
    "platform": "DESKTOP_JAVA | ANDROID"
  }
Response 200:
  {
    "licenseToken": "string (signed JWT)",
    "plan": "TRIAL | PRO | ENTERPRISE",
    "expiresAt": "ISO8601",
    "gracePeriodDays": 7,
    "features": ["POS","INSTALLMENTS","WARRANTY","DELIVERY"]
  }
Response 400: { "error": "INVALID_KEY | WRONG_PRODUCT | KEY_EXPIRED | DEVICE_LIMIT" }

POST /api/v1/licensing/validate
Request: { "licenseToken": "string", "productCode": "string", "installationId": "string" }
Response 200: { "valid": true, "plan": "PRO", "expiresAt": "..." }
Response 401: { "valid": false, "reason": "EXPIRED | REVOKED | INVALID" }

GET /api/v1/updates/latest?productCode=ELECTRO_FURNITURE
Response: { "version": "1.2.0", "downloadUrl": "...", "releaseNotes": "...", "mandatory": false }

## Local Token Verification

- Public key embedded in Desktop JAR (cannot be modified by user)
- Token is a signed JWT: HS256 or RS256 (RS256 preferred)
- Verification: check signature + expiry + productCode claim + installationId claim
- If offline and token valid and within grace period: ALLOW
- If offline and token expired beyond grace period: BLOCK with clear message

## Security

- Activation key never stored in source code
- License token stored encrypted (AES-256) in local config file
- installationId: UUID v4, generated once, stored in local config
- deviceId: hardware fingerprint (MAC+CPU serial hash)

## Acceptance Test Plan

| Test | Expected |
|------|----------|
| Valid key for ELECTRO_FURNITURE | Activation succeeds, token stored |
| Valid key for QUINCAILLERIE_PRO | Activation fails: WRONG_PRODUCT |
| Already-used key (other device, limit=1) | Fails: DEVICE_LIMIT |
| Non-existent key | Fails: INVALID_KEY |
| Internet down on first activation | Fails with clear error, app does not open |
| Internet down after activation (within grace) | App opens, shows warning |
| Internet down after grace period expires | App blocked, shows instructions |
| Re-activation on same device | Succeeds (idempotent) |

## Critical Gate

Before enabling activation in production:
Run full test: Generate key in DeveloperCenter -> Activate from a test machine -> 
Verify device appears in DeveloperCenter -> Revoke -> Verify app blocks.
FAILURE = Critical Error. Do not ship until this test passes end-to-end.
