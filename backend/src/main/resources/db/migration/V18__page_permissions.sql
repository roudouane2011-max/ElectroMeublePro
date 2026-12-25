-- ============================================================
-- V18__page_permissions.sql
-- Page-level granular permissions for user screen visibility
-- ============================================================

INSERT INTO permissions (id, code, description, module) VALUES
    (gen_random_uuid(), 'PAGE_DASHBOARD',   'عرض لوحة التحكم الرئيسية',        'pages'),
    (gen_random_uuid(), 'PAGE_POS',         'عرض نقطة البيع (الكاشير)',        'pages'),
    (gen_random_uuid(), 'PAGE_PRODUCTS',    'عرض المنتجات والكتالوج',          'pages'),
    (gen_random_uuid(), 'PAGE_INVENTORY',   'عرض المخزون وحركات المستودع',      'pages'),
    (gen_random_uuid(), 'PAGE_WAREHOUSES',  'عرض المستودعات',                  'pages'),
    (gen_random_uuid(), 'PAGE_STOCK_COUNT', 'عرض الجرد المخزني',               'pages'),
    (gen_random_uuid(), 'PAGE_CUSTOMERS',   'عرض قائمة العملاء',               'pages'),
    (gen_random_uuid(), 'PAGE_SALES',       'عرض فواتير المبيعات',             'pages'),
    (gen_random_uuid(), 'PAGE_PURCHASES',   'عرض المشتريات والموردين',         'pages'),
    (gen_random_uuid(), 'PAGE_CREDIT',      'عرض عقود التقسيط والائتمان',      'pages'),
    (gen_random_uuid(), 'PAGE_REPORTS',     'عرض التقارير والإحصائيات',        'pages'),
    (gen_random_uuid(), 'PAGE_DEBTS',       'عرض سجل الديون والمستحقات',       'pages'),
    (gen_random_uuid(), 'PAGE_ZAKAT',       'عرض حاسبة الزكاة',                'pages'),
    (gen_random_uuid(), 'PAGE_USERS',       'عرض الموظفين وإدارة الصلاحيات',   'pages'),
    (gen_random_uuid(), 'PAGE_SETTINGS',    'عرض إعدادات النظام',              'pages')
ON CONFLICT (code) DO NOTHING;

-- Grant all page permissions to OWNER, ADMIN, and MANAGER roles
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE (r.name IN ('OWNER', 'ROLE_OWNER', 'ADMIN', 'ROLE_ADMIN', 'MANAGER', 'ROLE_MANAGER'))
  AND p.code LIKE 'PAGE_%'
ON CONFLICT DO NOTHING;

-- Grant default page permissions to CASHIER role
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name IN ('CASHIER', 'ROLE_CASHIER')
  AND p.code IN ('PAGE_POS', 'PAGE_SALES', 'PAGE_CUSTOMERS')
ON CONFLICT DO NOTHING;

-- Grant default page permissions to SELLER role
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name IN ('SELLER', 'ROLE_SELLER')
  AND p.code IN ('PAGE_POS', 'PAGE_SALES', 'PAGE_CUSTOMERS', 'PAGE_PRODUCTS')
ON CONFLICT DO NOTHING;

-- Grant default page permissions to STOCK_MANAGER role
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name IN ('STOCK_MANAGER', 'ROLE_STOCK_MANAGER')
  AND p.code IN ('PAGE_PRODUCTS', 'PAGE_INVENTORY', 'PAGE_WAREHOUSES', 'PAGE_STOCK_COUNT', 'PAGE_PURCHASES')
ON CONFLICT DO NOTHING;

-- Grant default page permissions to INSTALLMENT_SELLER role
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name IN ('INSTALLMENT_SELLER', 'ROLE_INSTALLMENT_SELLER')
  AND p.code IN ('PAGE_CREDIT', 'PAGE_CUSTOMERS', 'PAGE_POS', 'PAGE_SALES', 'PAGE_PRODUCTS', 'PAGE_DEBTS')
ON CONFLICT DO NOTHING;
