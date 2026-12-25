> Source uploaded 2026-12-25 from owner's PC `D:\App\DevAdminPanel\ElectroMeublePro` (code only; build outputs, installer packages, backups and secrets excluded). Secrets are read from environment variables.

# ElectroFurniture — Retail Management System

> نظام إدارة متكامل لمحلات بيع الأجهزة الكهرومنزلية والأثاث

## التقنيات

| المكوّن | التقنية |
|---------|---------|
| Backend | Java 25 LTS + Spring Boot 3.5 |
| قاعدة البيانات | PostgreSQL (المنفذ 5434) |
| Desktop | Java 25 + JavaFX 25 |
| Android | Kotlin + Jetpack Compose |

## البدء السريع

### 1. متطلبات التشغيل
- Java 25 LTS (Temurin)
- Maven 3.9+
- PostgreSQL يعمل على المنفذ 5434 (postgresql-quincaillerie)
- Docker (للاختبارات فقط)

### 2. إعداد قاعدة البيانات
```powershell
# Create the electrofurniture database
& 'C:\...\psql.exe' -U postgres -p 5434 -c "CREATE DATABASE electrofurniture;"
```

### 3. تشغيل الـ Backend

الأسرار (كلمة سر قاعدة البيانات، مفتاح JWT) تأتي من `.env` في جذر المستودع — **لا توجد قيم افتراضية في الكود** (يُرفض الإقلاع بدونها):

```powershell
# أول مرة فقط: أنشئ ملف البيئة
copy ..\.env.example ..\.env    # ثم عدّل القيم

# في كل جلسة تشغيل:
. ..\init-dev-env.ps1
cd backend
mvn spring-boot:run
```

الـ API يعمل على: http://localhost:8080
Swagger UI: http://localhost:8080/swagger-ui.html

### 4. الإعداد الأول
```bash
# Check initialization status
GET /api/v1/setup/status

# Initialize store (first time only)
POST /api/v1/setup/initialize
{
  "storeName": "محل الأثاث",
  "adminUsername": "admin",
  "adminPassword": "yourpassword",
  "adminFullName": "محمد أمين"
}
```

### 5. تسجيل الدخول
```bash
POST /api/v1/auth/login
{
  "storeId": "<UUID from setup>",
  "username": "admin",
  "password": "yourpassword"
}
```

## المراحل

| المرحلة | الوصف | الحالة |
|---------|-------|--------|
| 0 — الترخيص | ربط لوحة الإدارة | تصميم ✅ |
| 1 — الأساس | Backend، Auth، RBAC | ✅ |
| 2 — المنتجات | Products، Stock، Warehouses | ✅ |
| 3 — POS | البيع، الفواتير، التقسيط | ✅ |
| 4 — العملاء | Customers، CRM، أرصدة | ✅ |
| 5 — الضمان | Warranty & Claims | ✅ |
| 6 — التوصيل | Delivery & Logistics | ✅ |
| 7 — المشتريات | Purchases، Landed Cost، AI Scan | ✅ |
| 8 — Desktop | JavaFX 25 App (POS، طباعة، ثيمات، RTL) | ✅ |
| 9 — Android | Mobile App (Kotlin + Compose + Offline) | ✅ |
| 10 — الإنتاج | Packaging, Installer, Docker, Backup | 🔜 التالي |

## هيكل المشروع
```
ElectroFurniture/
├── backend/          Spring Boot API
├── desktop/          JavaFX Desktop App (Phase 3+)
├── android/          Kotlin Android App (Phase 9)
├── shared/           Shared models/contracts
├── installer/        Installer scripts
└── docs/
    ├── ARCHITECTURE.md
    ├── DECISIONS.md
    └── LICENSING.md
```
