-- V16__scf_chart_of_accounts.sql
-- Algerian Accounting System (Système Comptable Financier - SCF) for ElectroMeublePro
-- Integrated with Retail Sales, Installments, Credit Contracts & Purchases

-- 1. Chart of Accounts (دليل الحسابات المحاسبي الجزائري القياسي)
CREATE TABLE IF NOT EXISTS chart_of_accounts (
    id                   BIGSERIAL PRIMARY KEY,
    account_code         VARCHAR(20) NOT NULL UNIQUE,
    name_ar              VARCHAR(200) NOT NULL,
    name_fr              VARCHAR(200) NOT NULL,
    account_class        INT NOT NULL, -- 1 to 7 (SCF Classes)
    parent_code          VARCHAR(20),
    normal_balance       VARCHAR(10) NOT NULL DEFAULT 'DEBIT', -- 'DEBIT' or 'CREDIT'
    allow_reconciliation BOOLEAN NOT NULL DEFAULT FALSE,
    is_active            BOOLEAN NOT NULL DEFAULT TRUE,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_emp_coa_code ON chart_of_accounts(account_code);
CREATE INDEX IF NOT EXISTS idx_emp_coa_class ON chart_of_accounts(account_class);
CREATE INDEX IF NOT EXISTS idx_emp_coa_active ON chart_of_accounts(is_active);

-- Seed Algerian SCF Accounts tailored for ElectroMeuble (Electronics & Furniture)
INSERT INTO chart_of_accounts (account_code, name_ar, name_fr, account_class, normal_balance, allow_reconciliation) VALUES
    -- Class 1: Capitaux
    ('101000', 'رأس مال المؤسسة', 'Capital de l''entreprise', 1, 'CREDIT', FALSE),
    ('120000', 'نتيجة الدورة المالية (ربح)', 'Résultat de l''exercice (Bénéfice)', 1, 'CREDIT', FALSE),
    ('129000', 'نتيجة الدورة المالية (خسارة)', 'Résultat de l''exercice (Perte)', 1, 'DEBIT', FALSE),

    -- Class 2: Immobilisations
    ('218200', 'شاحنات ومركبات التوصيل والنقل', 'Matériel de transport et livraison', 2, 'DEBIT', FALSE),
    ('218400', 'أثاث وتجهيزات صالات العرض والمعارض', 'Mobilier et agencement des showrooms', 2, 'DEBIT', FALSE),
    ('218500', 'معدات الإعلام الآلي والمحاسبة', 'Matériel informatique et de bureau', 2, 'DEBIT', FALSE),
    ('281820', 'اهتلاك مركبات النقل والتوصيل', 'Amortissement matériel de transport', 2, 'CREDIT', FALSE),

    -- Class 3: Stocks
    ('301000', 'مخزون الأجهزة الكهرومنزلية', 'Stocks d''équipements électroménagers', 3, 'DEBIT', TRUE),
    ('302000', 'مخزون الأثاث المنزلي والمكتبي', 'Stocks de meubles et salons', 3, 'DEBIT', TRUE),
    ('303000', 'مخزون قطع الغيار ولوازم الصيانة', 'Stocks pièces de rechange et SAV', 3, 'DEBIT', TRUE),
    ('380000', 'مشتريات البضائع المخزنة (وسيط)', 'Achats de marchandises stockées', 3, 'DEBIT', TRUE),

    -- Class 4: Tiers (Clients, Installments, Suppliers, Taxes)
    ('401000', 'الموردون (تجهيزات وبضائع)', 'Fournisseurs de marchandises', 4, 'CREDIT', TRUE),
    ('411100', 'زبائن البيع الفوري / النقدي', 'Clients ventes au comptant', 4, 'DEBIT', TRUE),
    ('411200', 'زبائن البيع بالتقسيط والائتمان', 'Clients - Ventes à crédit et tempérament', 4, 'DEBIT', TRUE),
    ('419000', 'تسبيقات الزبائن والدفعات الأولى', 'Clients créditeurs et avances / acomptes', 4, 'CREDIT', TRUE),
    ('421000', 'المستخدمون - الأجور المستحقة', 'Personnel - Rémunérations dues', 4, 'CREDIT', TRUE),
    ('444000', 'الدولة - الضرائب والرسوم المستحقة', 'Etat - Impôts et taxes', 4, 'CREDIT', TRUE),
    ('445600', 'الرسم على القيمة المضافة المسترجع', 'TVA déductible sur achats', 4, 'DEBIT', TRUE),
    ('445700', 'الرسم على القيمة المضافة المحصل', 'TVA collectée sur ventes', 4, 'CREDIT', TRUE),

    -- Class 5: Financiers & Trésorerie
    ('512000', 'البنك (حساب جاري)', 'Banque (Compte courant)', 5, 'DEBIT', TRUE),
    ('531000', 'الصندوق الرئيسي للمؤسسة', 'Caisse principale', 5, 'DEBIT', TRUE),
    ('531100', 'صندوق نقطة البيع (POS)', 'Caisse magasin / point de vente', 5, 'DEBIT', TRUE),
    ('581000', 'التحويلات المالية الداخلية', 'Virements internes', 5, 'DEBIT', TRUE),

    -- Class 6: Charges
    ('600100', 'مشتريات الأجهزة الكهرومنزلية المباعة', 'Achats vendus d''électroménager (COGS)', 6, 'DEBIT', FALSE),
    ('600200', 'مشتريات الأثاث المباع (تكلفة المبيعات)', 'Achats vendus de meubles (COGS)', 6, 'DEBIT', FALSE),
    ('613000', 'إيجار المعارض والمستودعات التجارية', 'Locations immobilières et showrooms', 6, 'DEBIT', FALSE),
    ('615000', 'مصاريف الصيانة والضمان (SAV)', 'Frais d''entretien et de garantie SAV', 6, 'DEBIT', FALSE),
    ('624000', 'مصاريف نقل وتوصيل الأثاث للزبائن', 'Transports sur ventes et livraisons', 6, 'DEBIT', FALSE),
    ('626000', 'مصاريف الاتصالات والإنترنت والبرمجيات', 'Frais de télécommunications', 6, 'DEBIT', FALSE),
    ('627000', 'العمولات والمصاريف المصرفية', 'Frais et services bancaires', 6, 'DEBIT', FALSE),
    ('641000', 'أجور ورواتب العمال ومندوبي المبيعات', 'Rémunérations du personnel', 6, 'DEBIT', FALSE),
    ('681000', 'مخصصات الاهتلاكات والمؤونات', 'Dotations aux amortissements', 6, 'DEBIT', FALSE),

    -- Class 7: Produits
    ('700100', 'مبيعات الأجهزة الكهرومنزلية', 'Ventes d''équipements électroménagers', 7, 'CREDIT', FALSE),
    ('700200', 'مبيعات الأثاث المنزلي والمكتبي', 'Ventes de meubles et literie', 7, 'CREDIT', FALSE),
    ('706000', 'إيرادات خدمات التركيب والتوصيل', 'Prestations de montage et livraison', 7, 'CREDIT', FALSE),
    ('709000', 'التخفيضات والخصومات الممنوحة للزبائن', 'Rabais, remises et ristournes accordés', 7, 'DEBIT', FALSE),
    ('768000', 'إيرادات مالية وهوامش التقسيط', 'Marges financières sur ventes à tempérament', 7, 'CREDIT', FALSE),
    ('758000', 'إيرادات تسيير جارية أخرى', 'Autres produits de gestion courante', 7, 'CREDIT', FALSE)
ON CONFLICT (account_code) DO NOTHING;

-- 2. Fiscal Years (السنوات المالية)
CREATE TABLE IF NOT EXISTS fiscal_years (
    id                BIGSERIAL PRIMARY KEY,
    name              VARCHAR(50) NOT NULL UNIQUE,
    start_date        DATE NOT NULL,
    end_date          DATE NOT NULL,
    is_closed         BOOLEAN NOT NULL DEFAULT FALSE,
    closed_at         TIMESTAMPTZ,
    closed_by         UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3. Accounting Periods (الفترات المحاسبية الشهرية)
CREATE TABLE IF NOT EXISTS accounting_periods (
    id                BIGSERIAL PRIMARY KEY,
    fiscal_year_id    BIGINT NOT NULL REFERENCES fiscal_years(id) ON DELETE CASCADE,
    period_number     INT NOT NULL, -- 1 to 12
    name              VARCHAR(50) NOT NULL,
    start_date        DATE NOT NULL,
    end_date          DATE NOT NULL,
    is_closed         BOOLEAN NOT NULL DEFAULT FALSE,
    closed_at         TIMESTAMPTZ,
    closed_by         UUID REFERENCES users(id) ON DELETE SET NULL,
    UNIQUE (fiscal_year_id, period_number)
);

-- Seed current fiscal year (2026) and its 12 periods
DO $$
DECLARE
    fy_id BIGINT;
    m INT;
    m_start DATE;
    m_end DATE;
    m_name VARCHAR(50);
    months_ar TEXT[] := ARRAY['يناير', 'فيفري', 'مارس', 'أفريل', 'ماي', 'جوان', 'جويلية', 'أوت', 'سبتمبر', 'أكتوبر', 'نوفمبر', 'ديسمبر'];
BEGIN
    IF NOT EXISTS (SELECT 1 FROM fiscal_years WHERE name = 'السنة المالية 2026') THEN
        INSERT INTO fiscal_years (name, start_date, end_date, is_closed)
        VALUES ('السنة المالية 2026', '2026-01-01', '2026-12-31', FALSE)
        RETURNING id INTO fy_id;

        FOR m IN 1..12 LOOP
            m_start := make_date(2026, m, 1);
            m_end := (m_start + INTERVAL '1 month - 1 day')::DATE;
            m_name := months_ar[m] || ' 2026';

            INSERT INTO accounting_periods (fiscal_year_id, period_number, name, start_date, end_date, is_closed)
            VALUES (fy_id, m, m_name, m_start, m_end, FALSE);
        END LOOP;
    END IF;
END $$;

-- 4. Journal Entries (دفتر القيود اليومية المحاسبية المزدوجة المتوازنة)
CREATE TABLE IF NOT EXISTS journal_entries (
    id                BIGSERIAL PRIMARY KEY,
    entry_number      VARCHAR(40) NOT NULL UNIQUE,
    entry_date        DATE NOT NULL,
    fiscal_year_id    BIGINT REFERENCES fiscal_years(id) ON DELETE RESTRICT,
    period_id         BIGINT REFERENCES accounting_periods(id) ON DELETE RESTRICT,
    store_id          UUID REFERENCES stores(id) ON DELETE SET NULL,
    entry_type        VARCHAR(30) NOT NULL, -- 'SALE', 'INSTALLMENT_SALE', 'INSTALLMENT_PAYMENT', 'PURCHASE', 'EXPENSE', 'RETURN', 'MANUAL'
    source_document   VARCHAR(50),          -- Reference code e.g. 'INV-001', 'CR-002', 'PAY-003'
    description       VARCHAR(500) NOT NULL,
    total_debit       NUMERIC(14,2) NOT NULL DEFAULT 0,
    total_credit      NUMERIC(14,2) NOT NULL DEFAULT 0,
    status            VARCHAR(20) NOT NULL DEFAULT 'POSTED', -- 'DRAFT', 'POSTED', 'REVERSED'
    created_by        UUID REFERENCES users(id) ON DELETE SET NULL,
    posted_by         UUID REFERENCES users(id) ON DELETE SET NULL,
    posted_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    reversed_entry_id BIGINT REFERENCES journal_entries(id) ON DELETE SET NULL,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_balanced_entry CHECK (total_debit = total_credit)
);

CREATE INDEX IF NOT EXISTS idx_emp_je_number ON journal_entries(entry_number);
CREATE INDEX IF NOT EXISTS idx_emp_je_date ON journal_entries(entry_date);
CREATE INDEX IF NOT EXISTS idx_emp_je_type ON journal_entries(entry_type);
CREATE INDEX IF NOT EXISTS idx_emp_je_source ON journal_entries(source_document);

-- Sequence for Journal Entry numbering
CREATE SEQUENCE IF NOT EXISTS journal_entry_seq START 1;

-- 5. Journal Entry Lines (سطور القيد المحاسبي)
CREATE TABLE IF NOT EXISTS journal_entry_lines (
    id                BIGSERIAL PRIMARY KEY,
    journal_entry_id  BIGINT NOT NULL REFERENCES journal_entries(id) ON DELETE CASCADE,
    account_code      VARCHAR(20) NOT NULL REFERENCES chart_of_accounts(account_code) ON DELETE RESTRICT,
    line_number       INT NOT NULL,
    description       VARCHAR(300),
    debit_amount      NUMERIC(14,2) NOT NULL DEFAULT 0,
    credit_amount     NUMERIC(14,2) NOT NULL DEFAULT 0,
    customer_id       UUID REFERENCES customers(id) ON DELETE SET NULL,
    supplier_id       UUID REFERENCES suppliers(id) ON DELETE SET NULL,
    CONSTRAINT chk_line_amount CHECK (
        (debit_amount > 0 AND credit_amount = 0) OR 
        (credit_amount > 0 AND debit_amount = 0)
    )
);

CREATE INDEX IF NOT EXISTS idx_emp_jel_entry ON journal_entry_lines(journal_entry_id);
CREATE INDEX IF NOT EXISTS idx_emp_jel_account ON journal_entry_lines(account_code);

-- 6. Accounting Settings & Default Mappings
CREATE TABLE IF NOT EXISTS accounting_settings (
    id             BIGSERIAL PRIMARY KEY,
    setting_key    VARCHAR(100) NOT NULL UNIQUE,
    setting_value  VARCHAR(500) NOT NULL,
    description    VARCHAR(255),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO accounting_settings (setting_key, setting_value, description) VALUES
    ('account.sales.electro',        '700100', 'حساب مبيعات الأجهزة الكهرومنزلية'),
    ('account.sales.furniture',      '700200', 'حساب مبيعات الأثاث والتجهيزات'),
    ('account.sales.services',       '706000', 'حساب إيرادات خدمات التركيب والتوصيل'),
    ('account.finance.margin',       '768000', 'حساب هوامش وإيرادات البيع بالتقسيط'),
    ('account.customer.cash',        '411100', 'حساب زبائن البيع الفوري / النقدي'),
    ('account.customer.installment', '411200', 'حساب زبائن البيع بالتقسيط والائتمان'),
    ('account.customer.downpayment', '419000', 'حساب تسبيقات الزبائن والدفعات الأولى'),
    ('account.purchases.default',    '380000', 'حساب مشتريات البضائع المخزنة الوسيط'),
    ('account.supplier.default',     '401000', 'حساب الموردين'),
    ('account.cash.default',         '531100', 'حساب صندوق نقطة البيع POS'),
    ('account.bank.default',         '512000', 'حساب البنك الرئيسي'),
    ('account.vat.collected',        '445700', 'حساب رسم القيمة المضافة المحصل على المبيعات'),
    ('account.vat.deductible',       '445600', 'حساب رسم القيمة المضافة المسترجع على المشتريات'),
    ('accounting.auto_post',         'true',   'تفعيل الترحيل المحاسبي الآلي عند البيع والتقسيط والمشتريات')
ON CONFLICT (setting_key) DO NOTHING;

-- 7. Add accounting tracking columns to operational tables
ALTER TABLE sales 
    ADD COLUMN IF NOT EXISTS accounting_posted BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS journal_entry_id BIGINT REFERENCES journal_entries(id) ON DELETE SET NULL;

ALTER TABLE purchases 
    ADD COLUMN IF NOT EXISTS accounting_posted BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS journal_entry_id BIGINT REFERENCES journal_entries(id) ON DELETE SET NULL;

ALTER TABLE credit_contracts 
    ADD COLUMN IF NOT EXISTS accounting_posted BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS journal_entry_id BIGINT REFERENCES journal_entries(id) ON DELETE SET NULL;

ALTER TABLE installment_payments 
    ADD COLUMN IF NOT EXISTS accounting_posted BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS journal_entry_id BIGINT REFERENCES journal_entries(id) ON DELETE SET NULL;
