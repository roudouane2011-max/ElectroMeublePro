# دليل التطبيق المرافق المكتبي والأندرويد (ElectroMeublePro Android Companion)

تطبيق **ElectroMeublePro Mobile Companion** هو تطبيق هاتف أصلي (Native Android - Kotlin + Jetpack Compose) صُمم ليعمل كتابع مباشر ومرافق لبرنامج المتجر الرئيسي (Desktop + Spring Boot Backend) عبر شبكة Wi-Fi المحلية (LAN-Only).

---

## 1. البنية التحتية والشبكة (Architecture)

```mermaid
graph TD
    subgraph LAN [شبكة المتجر المحلية - Wi-Fi LAN]
        Server[خادم المتجر الرئيسي - Spring Boot :8085]
        Desktop[البرنامج المكتبي - JavaFX Desktop]
        Phone1[هاتف المالك - Owner Approvals & KPIs]
        Phone2[هاتف البائع - Sales POS & Barcode Scanner]
        Phone3[هاتف السائق - Deliveries Management]

        Server <--> Desktop
        Server <-->|REST LAN HTTP /api/v1| Phone1
        Server <-->|REST LAN HTTP /api/v1| Phone2
        Server <-->|REST LAN HTTP /api/v1| Phone3
    end
```

- **المنفذ الافتراضي:** `8085` (مسار الـ API الموحد `/api/v1`).
- **محلي فقط (LAN-Only):** لا يعتمد على أي خدمات سحابية خارجية (Firebase / VPS / ngrok).
- **التشفير وحماية البيانات:**
  - حجب أسعار الشراء وهوامش الربح تلقائياً عند طلب كتالوج المنتجات من الهاتف إلا للمستخدمين ذوي الصلاحية الإدارية الصريحة (`VIEW_COST_PRICE`).
  - تخزين محلي آمن في الهاتف لقاعدة بيانات Room المشفرة.

---

## 2. آلية الاقتران المباشر (QR Code Pairing Protocol)

1. يقوم المالك من البرنامج المكتبي بفتح: **الإعدادات -> الأجهزة المتصلة -> إضافة جهاز مرافق جديد**.
2. يقوم الخادم بتوليد رمز اقتران مؤقت مكون من 6 أرقام مع تشفير عنوان IP المحلي للمتجر ورمز المتجر (صالح لمدة 5 دقائق):
   - `POST /api/v1/devices/pairing-code`
3. يُعرض الرمز كـ **QR Code** على شاشة الحاسوب.
4. يفتح المستخدم تطبيق الهاتف، حيث تظهر شاشة [PairingScreen.kt](file:///f:/App/DevAdminPanel/ElectroMeublePro/android/app/src/main/java/com/electrofurniture/mobile/ui/pairing/PairingScreen.kt):
   - **المسح التلقائي:** عبر CameraX + ZXing لقراءة الرمز مباشرة وبدء الاتصال بالخادم.
   - **الإدخال اليدوي:** متاح كخيار بديل بإدخال IP الخادم ورمز الأرقام الستة.
5. يتم ربط بصمة الجهاز الفريدة `deviceFingerprint` بمتجر الحاسوب واعتماده بشكل دائم.

---

## 3. محرك المزامنة غير المتصلة (Offline-First Sync Engine)

يعمل التطبيق بكفاءة كاملة حتى في حال انقطاع شبكة Wi-Fi أو خروج الموظف من نطاق الشبكة:

1. **السحب التدريجي للفروقات (Delta Pull):**
   - نقطة الاتصال: `GET /api/v1/sync/changes?since={lastSyncTime}`.
   - تقوم بجلب التغييرات التي طرأت منذ آخر مزامنة فقط (منتجات معدلة، مستويات المخزون، عملاء جدد، مبيعات، أقساط، وسجلات الحذف `deletions`).
2. **طابور العمليات المعلقة (Sync Queue):**
   - تُخزن كافة العمليات المنفذة في وضع عدم الاتصال (تسجيل مبيعات POS، جرد المخزون، تحديث التوصيل) في جدول Room `sync_queue` بمفاتيح عدم التكرار (`idempotencyKey`).
3. **التفريغ والمزامنة التلقائية بالخلفية:**
   - يقوم مجدول المهام [SyncWorker.kt](file:///f:/App/DevAdminPanel/ElectroMeublePro/android/app/src/main/java/com/electrofurniture/mobile/data/sync/SyncWorker.kt) (عبر AndroidX WorkManager) بتفريغ الطابور ورفع العمليات إلى `POST /api/v1/sync/push` فور توفر اتصال بالشبكة المحلية.

---

## 4. وظائف التطبيق حسب الأدوار والصلاحيات (Role-Driven Navigation)

شريط التنقل السفلي في [MainActivity.kt](file:///f:/App/DevAdminPanel/ElectroMeublePro/android/app/src/main/java/com/electrofurniture/mobile/MainActivity.kt) ديناميكي ويتحدد وفق صلاحيات المستخدم المسجلة في الخادم:

- **لوحة تحكم المالك والموافقات الإدارية (Owner / Manager):**
  - شاشة [ApprovalsScreen.kt](file:///f:/App/DevAdminPanel/ElectroMeublePro/android/app/src/main/java/com/electrofurniture/mobile/ui/approvals/ApprovalsScreen.kt) تعرض مؤشرات أداء حية (إجمالي المبيعات، النقد المحصل، التوصيلات المعلقة، الأقساط المستحقة).
  - إشعار ولائحة فورية بطلبات تجاوز الخصم، وتجاوز سقف الائتمان، والإرجاع مع أزرار قبول/رفض لحظية.
- **نقطة البيع السريعة (Sales POS):**
  - شاشة [QuickSaleScreen.kt](file:///f:/App/DevAdminPanel/ElectroMeublePro/android/app/src/main/java/com/electrofurniture/mobile/ui/sales/QuickSaleScreen.kt) تدعم اختيار الزبون العابر أو المسجل، فحص الديون، إدخال الأرقام التسلسلية للأجهزة الكهرومنزلية، والدفع نقداً أو بالتقسيط/الأجل مع إنشاء إيصال فوري.
- **إدارة المستودع والجرد (Inventory & Stock):**
  - شاشة [InventoryScreen.kt](file:///f:/App/DevAdminPanel/ElectroMeublePro/android/app/src/main/java/com/electrofurniture/mobile/ui/inventory/InventoryScreen.kt) للبحث في دليل المنتجات وشارات توفر المخزون ونافذة الجرد السريع.
- **إدارة التوصيل للسائقين (Deliveries):**
  - شاشة [DeliveriesScreen.kt](file:///f:/App/DevAdminPanel/ElectroMeublePro/android/app/src/main/java/com/electrofurniture/mobile/ui/delivery/DeliveriesScreen.kt) لعرض مهام التوصيل، والاتصال المباشر برقم العميل، وتحديث حالة التسليم والملاحظات.
- **الماسح المباشر (Barcode Scanner):**
  - شاشة [ScannerScreen.kt](file:///f:/App/DevAdminPanel/ElectroMeublePro/android/app/src/main/java/com/electrofurniture/mobile/ui/scanner/ScannerScreen.kt) تدعم المسح الفوري بالكاميرا عبر CameraX ونقل الصنف إلى السلة أو الجرد بنقرة زر واحدة.

---

## 5. بناء الحزم والتحقق (Build & Packaging)

- **ملف حزمة أندرويد (APK):**
  - المسار: `android/app/build/outputs/apk/debug/app-debug.apk`
- **أوامر التحقق والتشغيل:**
  ```powershell
  # تجميع تطبيق أندرويد
  cd android
  .\gradlew.bat assembleDebug

  # تشغيل اختبارات أندرويد
  .\gradlew.bat testDebugUnitTest

  # تشغيل اختبارات الربط بالخادم
  cd ../backend
  mvn test -Dtest=MobileCompanionIntegrationTest
  ```
