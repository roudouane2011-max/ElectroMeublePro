-- ============================================================
-- V11__reseed_permissions_grants.sql
-- Re-seed all permissions and grant them to OWNER role
-- ============================================================

-- 1) Insert all permissions (idempotent)
INSERT INTO permissions (id, code, description, module) VALUES
    (gen_random_uuid(), 'AUTH_LOGIN',                  'Login',                         'auth'),
    (gen_random_uuid(), 'PRODUCT_VIEW',                'View products',                 'products'),
    (gen_random_uuid(), 'PRODUCT_CREATE',              'Create products',               'products'),
    (gen_random_uuid(), 'PRODUCT_UPDATE',              'Update products',               'products'),
    (gen_random_uuid(), 'PRODUCT_DELETE',              'Delete products',               'products'),
    (gen_random_uuid(), 'PRODUCT_VIEW_COST',           'View purchase cost',            'products'),
    (gen_random_uuid(), 'STOCK_VIEW',                  'View stock',                    'inventory'),
    (gen_random_uuid(), 'STOCK_ADJUST',                'Adjust stock',                  'inventory'),
    (gen_random_uuid(), 'STOCK_ALLOW_NEGATIVE',        'Allow negative stock',          'inventory'),
    (gen_random_uuid(), 'STOCK_TRANSFER',              'Transfer stock',                'inventory'),
    (gen_random_uuid(), 'SALE_CREATE',                 'Create sale',                   'sales'),
    (gen_random_uuid(), 'SALE_VIEW',                   'View sales',                    'sales'),
    (gen_random_uuid(), 'SALE_VIEW_OWN',               'View own sales',                'sales'),
    (gen_random_uuid(), 'SALE_VOID',                   'Void sale',                     'sales'),
    (gen_random_uuid(), 'SALE_CANCEL',                 'Cancel sale',                   'sales'),
    (gen_random_uuid(), 'SALE_APPLY_DISCOUNT',         'Apply discount',                'sales'),
    (gen_random_uuid(), 'SALE_DISCOUNT_OVERRIDE',      'Override discount',             'sales'),
    (gen_random_uuid(), 'SALE_BELOW_COST',             'Sell below cost',               'sales'),
    (gen_random_uuid(), 'PAYMENT_CREATE',              'Create payment',                'sales'),
    (gen_random_uuid(), 'PAYMENT_VIEW',                'View payments',                 'sales'),
    (gen_random_uuid(), 'CUSTOMER_VIEW',               'View customers',                'customers'),
    (gen_random_uuid(), 'CUSTOMER_CREATE',             'Create customers',              'customers'),
    (gen_random_uuid(), 'CUSTOMER_UPDATE',             'Update customers',              'customers'),
    (gen_random_uuid(), 'CUSTOMER_EDIT',               'Edit customers',                'customers'),
    (gen_random_uuid(), 'CUSTOMER_DELETE',             'Delete customers',              'customers'),
    (gen_random_uuid(), 'INSTALLMENT_VIEW',            'View installments',             'installments'),
    (gen_random_uuid(), 'INSTALLMENT_CREATE',          'Create installments',           'installments'),
    (gen_random_uuid(), 'INSTALLMENT_PAY',             'Pay installments',              'installments'),
    (gen_random_uuid(), 'CREDIT_VIEW',                 'View credit contracts',         'credit'),
    (gen_random_uuid(), 'CREDIT_CREATE',               'Create credit contracts',       'credit'),
    (gen_random_uuid(), 'CREDIT_APPROVE',              'Approve credit contracts',      'credit'),
    (gen_random_uuid(), 'CREDIT_OVERRIDE_LIMIT',       'Override credit limit',         'credit'),
    (gen_random_uuid(), 'CREDIT_CANCEL',               'Cancel credit contracts',       'credit'),
    (gen_random_uuid(), 'CREDIT_PAYMENT',              'Record credit payments',        'credit'),
    (gen_random_uuid(), 'CREDIT_SETTINGS',             'Credit settings',               'credit'),
    (gen_random_uuid(), 'PURCHASE_VIEW',               'View purchases',                'purchases'),
    (gen_random_uuid(), 'PURCHASE_CREATE',             'Create purchases',              'purchases'),
    (gen_random_uuid(), 'PURCHASE_CONFIRM',            'Confirm purchases',             'purchases'),
    (gen_random_uuid(), 'PURCHASE_CANCEL',             'Cancel purchases',              'purchases'),
    (gen_random_uuid(), 'SUPPLIER_VIEW',               'View suppliers',                'purchases'),
    (gen_random_uuid(), 'SUPPLIER_CREATE',             'Create suppliers',              'purchases'),
    (gen_random_uuid(), 'SUPPLIER_UPDATE',             'Update suppliers',              'purchases'),
    (gen_random_uuid(), 'WARRANTY_VIEW',               'View warranties',               'warranties'),
    (gen_random_uuid(), 'WARRANTY_MANAGE',             'Manage warranties',             'warranties'),
    (gen_random_uuid(), 'DELIVERY_VIEW',               'View deliveries',               'deliveries'),
    (gen_random_uuid(), 'DELIVERY_MANAGE',             'Manage deliveries',             'deliveries'),
    (gen_random_uuid(), 'DELIVERY_UPDATE_STATUS',      'Update delivery status',        'deliveries'),
    (gen_random_uuid(), 'RETURN_CREATE',               'Create returns',                'sales'),
    (gen_random_uuid(), 'RETURN_VIEW',                 'View returns',                  'sales'),
    (gen_random_uuid(), 'REPORT_SALES',                'View sales reports',            'reports'),
    (gen_random_uuid(), 'REPORT_PROFIT',               'View profit reports',           'reports'),
    (gen_random_uuid(), 'REPORT_STOCK',                'View stock reports',            'reports'),
    (gen_random_uuid(), 'REPORT_CUSTOMERS',            'View customer reports',         'reports'),
    (gen_random_uuid(), 'REPORT_SUPPLIERS',            'View supplier reports',         'reports'),
    (gen_random_uuid(), 'EXPENSE_VIEW',                'View expenses',                 'expenses'),
    (gen_random_uuid(), 'EXPENSE_CREATE',              'Create expenses',               'expenses'),
    (gen_random_uuid(), 'CASH_REGISTER_OPEN',          'Open cash register',            'cash'),
    (gen_random_uuid(), 'CASH_REGISTER_CLOSE',         'Close cash register',           'cash'),
    (gen_random_uuid(), 'USER_VIEW',                   'View users',                    'users'),
    (gen_random_uuid(), 'USER_CREATE',                 'Create users',                  'users'),
    (gen_random_uuid(), 'USER_UPDATE',                 'Update users',                  'users'),
    (gen_random_uuid(), 'USER_DELETE',                 'Delete users',                  'users'),
    (gen_random_uuid(), 'ROLE_MANAGE',                 'Manage roles',                  'users'),
    (gen_random_uuid(), 'SETTINGS_VIEW',               'View settings',                 'system'),
    (gen_random_uuid(), 'SETTINGS_UPDATE',             'Update settings',               'system'),
    (gen_random_uuid(), 'AUDIT_VIEW',                  'View audit logs',               'system'),
    (gen_random_uuid(), 'DEVICE_MANAGE',               'Manage devices',                'system'),
    (gen_random_uuid(), 'BACKUP_MANAGE',               'Manage backups',                'system')
ON CONFLICT (code) DO NOTHING;

-- 2) Grant EVERY permission to OWNER role (all stores)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'OWNER'
ON CONFLICT DO NOTHING;

-- 3) Grant to MANAGER (all except user/system management)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'MANAGER'
  AND p.module IN ('products','inventory','sales','customers','installments','credit',
                   'purchases','warranties','deliveries','reports','expenses','cash')
ON CONFLICT DO NOTHING;

-- 4) Grant to CASHIER (sales + basic)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'CASHIER'
  AND p.code IN ('AUTH_LOGIN','PRODUCT_VIEW','STOCK_VIEW','SALE_CREATE','SALE_VIEW',
                 'PAYMENT_CREATE','CUSTOMER_VIEW','CUSTOMER_CREATE','RETURN_CREATE',
                 'RETURN_VIEW','CASH_REGISTER_OPEN','CASH_REGISTER_CLOSE','CREDIT_VIEW',
                 'CREDIT_PAYMENT')
ON CONFLICT DO NOTHING;

-- 5) Grant to SELLER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'SELLER'
  AND p.code IN ('AUTH_LOGIN','PRODUCT_VIEW','STOCK_VIEW','SALE_CREATE','SALE_VIEW',
                 'CUSTOMER_VIEW','CUSTOMER_CREATE','PAYMENT_CREATE')
ON CONFLICT DO NOTHING;

-- 6) Grant to STOCK_MANAGER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'STOCK_MANAGER'
  AND p.code IN ('AUTH_LOGIN','PRODUCT_VIEW','PRODUCT_CREATE','PRODUCT_UPDATE',
                 'STOCK_VIEW','STOCK_ADJUST','STOCK_TRANSFER','REPORT_STOCK',
                 'PURCHASE_VIEW','PURCHASE_CREATE','PURCHASE_CONFIRM')
ON CONFLICT DO NOTHING;

-- 7) Grant to DELIVERY
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.name = 'DELIVERY'
  AND p.code IN ('AUTH_LOGIN','DELIVERY_VIEW','DELIVERY_MANAGE','DELIVERY_UPDATE_STATUS','CUSTOMER_VIEW')
ON CONFLICT DO NOTHING;