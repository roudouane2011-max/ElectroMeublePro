-- V15__invoice_templates_and_warranty_printing.sql
-- ElectroMeublePro: Visual Templates, Safe Atomic Numbering, Official Warranty A4 & Installment Contracts

-- 1. Create invoice_templates Table
CREATE TABLE IF NOT EXISTS invoice_templates (
    id                      BIGSERIAL PRIMARY KEY,
    code                    VARCHAR(50) NOT NULL UNIQUE,
    name                    VARCHAR(150) NOT NULL,
    paper_size              VARCHAR(20) NOT NULL DEFAULT 'A4', -- '80mm', '58mm', 'A4', 'A5', 'CUSTOM'
    store_id                UUID REFERENCES stores(id) ON DELETE SET NULL,
    doc_type                VARCHAR(30) NOT NULL DEFAULT 'ALL', -- 'ALL', 'SALE', 'PROFORMA', 'DELIVERY', 'WARRANTY', 'INSTALLMENT'
    is_active               BOOLEAN NOT NULL DEFAULT TRUE,
    is_default              BOOLEAN NOT NULL DEFAULT FALSE,
    is_system               BOOLEAN NOT NULL DEFAULT FALSE,
    version                 INT NOT NULL DEFAULT 1,
    config_json             TEXT NOT NULL,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_emp_inv_tpl_active ON invoice_templates(is_active);
CREATE INDEX IF NOT EXISTS idx_emp_inv_tpl_default ON invoice_templates(is_default);

-- 2. Create invoice_sequences Table for Safe Atomic Numbering
CREATE TABLE IF NOT EXISTS invoice_sequences (
    id                      BIGSERIAL PRIMARY KEY,
    store_id                UUID NOT NULL REFERENCES stores(id) ON DELETE CASCADE,
    doc_type                VARCHAR(20) NOT NULL, -- 'FV', 'BL', 'GR' (Garantie), 'CR' (Crédit)
    seq_year                INT NOT NULL,
    last_number             BIGINT NOT NULL DEFAULT 0,
    prefix                  VARCHAR(30) NOT NULL DEFAULT 'EM',
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_emp_store_doctype_year UNIQUE (store_id, doc_type, seq_year)
);

-- 3. Enhance sales with template and snapshot references if not present
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'sales' AND column_name = 'doc_type') THEN
        ALTER TABLE sales ADD COLUMN doc_type VARCHAR(20) NOT NULL DEFAULT 'FV';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'sales' AND column_name = 'template_id') THEN
        ALTER TABLE sales ADD COLUMN template_id BIGINT REFERENCES invoice_templates(id) ON DELETE SET NULL;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'sales' AND column_name = 'customer_snapshot') THEN
        ALTER TABLE sales ADD COLUMN customer_snapshot TEXT;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'sales' AND column_name = 'template_snapshot') THEN
        ALTER TABLE sales ADD COLUMN template_snapshot TEXT;
    END IF;
END $$;

-- 4. Seed Standard ElectroMeublePro Templates
-- A) MODERN_A4: Official Sales Invoice
INSERT INTO invoice_templates (code, name, paper_size, doc_type, is_active, is_default, is_system, version, config_json)
VALUES (
    'MODERN_A4',
    'فاتورة المبيعات العصرية A4 (ElectroMeuble Pro)',
    'A4',
    'SALE',
    TRUE,
    TRUE,
    TRUE,
    1,
    '{"paperSize":"A4","fontFamily":"Tajawal","fontSize":12,"headerFontSize":20,"density":"normal","lineHeight":1.5,"accentColor":"#1e3a8a","backgroundColor":"#ffffff","direction":"rtl","headerLayout":"logo-center","dateFormat":"dd/MM/yyyy","showLogo":true,"logoPosition":"center","logoWidth":180,"showStoreName":true,"showLegalDetails":true,"showAddress":true,"showPhone":true,"showDocTitle":true,"showDocNumber":true,"showDate":true,"showTime":false,"showCustomer":true,"showSubtotal":true,"showDiscount":true,"showTax":true,"showGrandTotal":true,"showPaidChange":true,"showPaidAmount":true,"showRemainingAmount":true,"showTafqeet":true,"showNotes":true,"showBankDetails":true,"showStamp":true,"showManagerSignature":true,"managerSignatureTitle":"توقيع وختم المؤسسة","managerSignatureUrl":"","showQr":true,"qrPosition":"footer","qrValueSource":"invoiceVerificationPayload","showBarcode":true,"barcode":{"enabled":true,"format":"CODE128","valueSource":"invoiceNumber","position":"footer","displayValue":true,"height":48,"widthScale":2},"showFooter":true,"footerMessage":"وثيقة بيع وتجهيزات كهرومنزلية محررة بالدينار الجزائري - شكراً لثقتكم","watermark":{"enabled":true,"opacity":0.04,"size":360,"position":"center","behindContent":true,"preserveAspectRatio":true},"columns":{"sku":true,"name":true,"qty":true,"unitPrice":true,"discount":true,"tax":true,"total":true},"blockOffsets":{},"blockZIndexes":{}}'
) ON CONFLICT (code) DO NOTHING;

-- B) WARRANTY_A4: Official Warranty Certificate for Electronics & Furniture
INSERT INTO invoice_templates (code, name, paper_size, doc_type, is_active, is_default, is_system, version, config_json)
VALUES (
    'WARRANTY_A4',
    'شهادة الضمان الرسمية A4 للأجهزة والأثاث',
    'A4',
    'WARRANTY',
    TRUE,
    FALSE,
    TRUE,
    1,
    '{"paperSize":"A4","fontFamily":"Tajawal","fontSize":12,"headerFontSize":22,"density":"normal","lineHeight":1.6,"accentColor":"#047857","backgroundColor":"#ffffff","direction":"rtl","headerLayout":"logo-center","dateFormat":"dd/MM/yyyy","showLogo":true,"logoPosition":"center","logoWidth":190,"showStoreName":true,"showLegalDetails":true,"showAddress":true,"showPhone":true,"showDocTitle":true,"docTitleCustom":"شهادة ضمان معتمدة للأجهزة الكهرومنزلية","showDocNumber":true,"showDate":true,"showTime":false,"showCustomer":true,"showSerialNumbers":true,"showWarrantyTerms":true,"warrantyTermsText":"1. يغطي هذا الضمان عيوب التصنيع وقطع الغيار الأصلية طيلة مدة الضمان المبينة أعلاه.\n2. لا يشمل الضمان الأعطال الناتجة عن سوء الاستخدام، التذبذب في التيار الكهربائي، أو الصيانة خارج الورش المعتمدة.\n3. يجب إبراز هذه الشهادة الأصلية مع الفاتورة عند طلب الصيانة أو الاستبدال.","showStamp":true,"showManagerSignature":true,"managerSignatureTitle":"توقيع مصلحة ما بعد البيع (SAV) والختم","showQr":true,"qrPosition":"footer","showFooter":true,"footerMessage":"مصلحة ما بعد البيع وخدمة الزبائن في خدمتكم على مدار أيام العمل","watermark":{"enabled":true,"opacity":0.05,"size":380,"position":"center","behindContent":true,"preserveAspectRatio":true},"columns":{"sku":true,"name":true,"serialNumber":true,"warrantyPeriod":true,"total":false},"blockOffsets":{},"blockZIndexes":{}}'
) ON CONFLICT (code) DO NOTHING;

-- C) DELIVERY_SLIP_A4: Official Delivery Voucher
INSERT INTO invoice_templates (code, name, paper_size, doc_type, is_active, is_default, is_system, version, config_json)
VALUES (
    'DELIVERY_SLIP_A4',
    'سند التسليم والتوصيل الرسمي A4 (Bon de Livraison)',
    'A4',
    'DELIVERY',
    TRUE,
    FALSE,
    TRUE,
    1,
    '{"paperSize":"A4","fontFamily":"Tajawal","fontSize":12,"headerFontSize":20,"density":"normal","lineHeight":1.5,"accentColor":"#4338ca","backgroundColor":"#ffffff","direction":"rtl","headerLayout":"logo-center","dateFormat":"dd/MM/yyyy","showLogo":true,"logoPosition":"center","logoWidth":160,"showStoreName":true,"showLegalDetails":true,"showAddress":true,"showPhone":true,"showDocTitle":true,"docTitleCustom":"سند تسليم بضائع وتجهيزات منزلية","showDocNumber":true,"showDate":true,"showCustomer":true,"showDriverDetails":true,"showDeliveryAddress":true,"showStamp":true,"showReceiverSignature":true,"receiverSignatureTitle":"توقيع واستلام المشتري (مع عبارة: استلمت البضاعة بحالة جيدة)","managerSignatureTitle":"توقيع أمين المخزن أو السائق","showFooter":true,"footerMessage":"البضاعة المسلمة تبقى تحت مسؤولية المشتري بعد التوقيع على هذا السند","columns":{"sku":true,"name":true,"qty":true,"unitPrice":false,"total":false},"blockOffsets":{},"blockZIndexes":{}}'
) ON CONFLICT (code) DO NOTHING;

-- D) INSTALLMENT_CONTRACT_A4: Installment Sale Contract & Schedule
INSERT INTO invoice_templates (code, name, paper_size, doc_type, is_active, is_default, is_system, version, config_json)
VALUES (
    'INSTALLMENT_CONTRACT_A4',
    'عقد البيع بالتقسيط الرسمي وجدول الاستحقاقات A4',
    'A4',
    'INSTALLMENT',
    TRUE,
    FALSE,
    TRUE,
    1,
    '{"paperSize":"A4","fontFamily":"Tajawal","fontSize":11.5,"headerFontSize":20,"density":"normal","lineHeight":1.5,"accentColor":"#b45309","backgroundColor":"#ffffff","direction":"rtl","headerLayout":"logo-center","dateFormat":"dd/MM/yyyy","showLogo":true,"logoPosition":"center","logoWidth":170,"showStoreName":true,"showLegalDetails":true,"showAddress":true,"showPhone":true,"showDocTitle":true,"docTitleCustom":"عقد بيع بالتقسيط وجدول سداد الأقساط الشهرية","showDocNumber":true,"showDate":true,"showCustomer":true,"showInstallmentPlan":true,"showGuarantorDetails":true,"contractTermsText":"بموجب هذا العقد، يتعهد الطرف الثاني (المشتري) بسداد كافة الأقساط المحددة في جدول الاستحقاقات أدناه في مواعيدها دون تأخير، وفي حال الإخلال بالسداد يحق للمؤسسة اتخاذ الإجراءات القانونية اللازمة وفقاً للتشريع الجزائري المعمول به.","showStamp":true,"showCustomerSignature":true,"customerSignatureTitle":"توقيع وبصمة المشتري (قرأت ووافقت على الشروط)","managerSignatureTitle":"توقيع وختم إدارة المبيعات والائتمان","showFooter":true,"footerMessage":"نسخة أصلية محفوظة لدى المؤسسة والمشتري","columns":{"installmentNo":true,"dueDate":true,"amount":true,"status":true},"blockOffsets":{},"blockZIndexes":{}}'
) ON CONFLICT (code) DO NOTHING;

-- E) THERMAL_80MM_STANDARD: POS 80mm Receipt
INSERT INTO invoice_templates (code, name, paper_size, doc_type, is_active, is_default, is_system, version, config_json)
VALUES (
    'THERMAL_80MM_STANDARD',
    'وصل الصندوق الحراري 80 مم (POS Ticket)',
    '80mm',
    'ALL',
    TRUE,
    FALSE,
    TRUE,
    1,
    '{"paperSize":"80mm","fontFamily":"Tajawal","fontSize":12,"headerFontSize":15,"density":"normal","lineHeight":1.3,"accentColor":"#000000","backgroundColor":"#ffffff","showLogo":true,"logoPosition":"center","logoWidth":140,"showStoreName":true,"showLegalDetails":true,"showAddress":true,"showPhone":true,"showDocTitle":true,"showDocNumber":true,"showDate":true,"showTime":true,"showCustomer":true,"showSubtotal":true,"showDiscount":true,"showTax":true,"showGrandTotal":true,"showPaidChange":true,"showTafqeet":true,"showNotes":true,"showBankDetails":false,"showStamp":false,"showQr":true,"showFooter":true,"footerMessage":"شكراً لزيارتكم ونتمنى رؤيتكم مجدداً!","watermark":{"enabled":false,"opacity":0.05,"size":200},"columns":{"sku":false,"name":true,"qty":true,"unitPrice":true,"discount":false,"tax":false,"total":true}}'
) ON CONFLICT (code) DO NOTHING;

-- F) INSTALLMENT_RECEIPT_80MM: Installment Payment Voucher 80mm
INSERT INTO invoice_templates (code, name, paper_size, doc_type, is_active, is_default, is_system, version, config_json)
VALUES (
    'INSTALLMENT_RECEIPT_80MM',
    'وصل دفع قسط حراري 80 مم (إيصال استلام دفعة)',
    '80mm',
    'INSTALLMENT',
    TRUE,
    FALSE,
    TRUE,
    1,
    '{"paperSize":"80mm","fontFamily":"Tajawal","fontSize":12,"headerFontSize":15,"density":"normal","lineHeight":1.3,"accentColor":"#000000","backgroundColor":"#ffffff","showLogo":true,"logoPosition":"center","logoWidth":130,"showStoreName":true,"showLegalDetails":true,"showAddress":true,"showPhone":true,"showDocTitle":true,"docTitleCustom":"وصل سداد قسط شهري","showDocNumber":true,"showDate":true,"showTime":true,"showCustomer":true,"showInstallmentNumber":true,"showPaidAmount":true,"showRemainingDebt":true,"showNextDueDate":true,"showCashier":true,"showQr":true,"showFooter":true,"footerMessage":"يرجى الاحتفاظ بهذا الوصل كإثبات سداد رسمي","columns":{"description":true,"amount":true}}'
) ON CONFLICT (code) DO NOTHING;
