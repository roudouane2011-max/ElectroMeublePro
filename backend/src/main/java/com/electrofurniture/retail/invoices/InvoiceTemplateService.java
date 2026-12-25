package com.electrofurniture.retail.invoices;

import com.electrofurniture.retail.stores.repository.StoreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class InvoiceTemplateService {

    private final InvoiceTemplateRepository templateRepository;
    private final StoreRepository storeRepository;

    public InvoiceTemplateService(InvoiceTemplateRepository templateRepository, StoreRepository storeRepository) {
        this.templateRepository = templateRepository;
        this.storeRepository = storeRepository;
    }

    @Transactional(readOnly = true)
    public List<InvoiceTemplateDto.Response> listAll(boolean activeOnly) {
        List<InvoiceTemplate> list = activeOnly
                ? templateRepository.findByActiveTrue()
                : templateRepository.findAll();

        return list.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public InvoiceTemplateDto.Response get(Long id) {
        return toResponse(find(id));
    }

    @Transactional(readOnly = true)
    public InvoiceTemplateDto.Response getByCode(String code) {
        InvoiceTemplate t = templateRepository.findByCode(code)
                .orElseThrow(() -> new IllegalArgumentException("قالب الفاتورة غير موجود: " + code));
        return toResponse(t);
    }

    public InvoiceTemplateDto.Response create(InvoiceTemplateDto.Request req) {
        if (templateRepository.findByCode(req.code()).isPresent()) {
            throw new IllegalArgumentException("رمز القالب مستخدم مسبقاً: " + req.code());
        }

        InvoiceTemplate t = new InvoiceTemplate();
        t.setCode(req.code());
        t.setName(req.name());
        t.setPaperSize(req.paperSize() != null ? req.paperSize() : "A4");
        t.setStoreId(req.storeId());
        t.setDocType(req.docType() != null ? req.docType() : "ALL");
        t.setActive(req.active() != null ? req.active() : true);
        t.setDefaultTemplate(Boolean.TRUE.equals(req.defaultTemplate()));
        t.setSystemTemplate(false);
        t.setVersion(1);
        t.setConfigJson(req.configJson());

        if (Boolean.TRUE.equals(t.getDefaultTemplate())) {
            unsetOtherDefaults(null);
        }

        templateRepository.save(t);
        return toResponse(t);
    }

    public InvoiceTemplateDto.Response update(Long id, InvoiceTemplateDto.Request req) {
        InvoiceTemplate t = find(id);

        t.setName(req.name());
        if (req.paperSize() != null) t.setPaperSize(req.paperSize());
        t.setStoreId(req.storeId());
        if (req.docType() != null) t.setDocType(req.docType());
        if (req.active() != null) t.setActive(req.active());
        t.setConfigJson(req.configJson());
        t.setVersion(t.getVersion() + 1);

        if (Boolean.TRUE.equals(req.defaultTemplate())) {
            unsetOtherDefaults(id);
            t.setDefaultTemplate(true);
        }

        templateRepository.save(t);
        return toResponse(t);
    }

    public void delete(Long id) {
        InvoiceTemplate t = find(id);
        if (Boolean.TRUE.equals(t.getSystemTemplate())) {
            throw new IllegalStateException("لا يمكن حذف قوالب النظام الأساسية");
        }
        templateRepository.delete(t);
    }

    public void setDefault(Long id) {
        InvoiceTemplate t = find(id);
        unsetOtherDefaults(id);
        t.setDefaultTemplate(true);
        t.setActive(true);
        templateRepository.save(t);
    }

    @Transactional(readOnly = true)
    public InvoiceTemplateDto.ResolvedTemplate resolveTemplate(java.util.UUID storeId, String docType) {
        String dt = (docType == null || docType.isBlank()) ? "SALE" : docType.trim().toUpperCase();

        // 1. By exact docType (e.g. WARRANTY, INSTALLMENT, DELIVERY)
        List<InvoiceTemplate> byDoc = templateRepository.findByDocType(dt);
        for (InvoiceTemplate t : byDoc) {
            if (Boolean.TRUE.equals(t.getActive())) {
                return toResolved(t, "DOC_TYPE");
            }
        }

        // 2. Global Default
        InvoiceTemplate def = templateRepository.findByDefaultTemplateTrue().orElse(null);
        if (def != null && Boolean.TRUE.equals(def.getActive())) {
            return toResolved(def, "GLOBAL_DEFAULT");
        }

        // 3. Fallback to MODERN_A4 or any active
        InvoiceTemplate fallback = templateRepository.findByCode("MODERN_A4")
                .or(() -> templateRepository.findByActiveTrue().stream().findFirst())
                .orElseThrow(() -> new IllegalStateException("لم يتم العثور على أي قالب طباعة نشط في النظام"));

        return toResolved(fallback, "SYSTEM_FALLBACK");
    }

    private void unsetOtherDefaults(Long excludeId) {
        List<InvoiceTemplate> defaults = templateRepository.findAll().stream()
                .filter(t -> Boolean.TRUE.equals(t.getDefaultTemplate()))
                .toList();

        for (InvoiceTemplate t : defaults) {
            if (excludeId == null || !t.getId().equals(excludeId)) {
                t.setDefaultTemplate(false);
                templateRepository.save(t);
            }
        }
    }

    private InvoiceTemplate find(Long id) {
        return templateRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("قالب الفاتورة غير موجود بمعرف: " + id));
    }

    private InvoiceTemplateDto.Response toResponse(InvoiceTemplate t) {
        String storeName = null;
        if (t.getStoreId() != null) {
            storeName = storeRepository.findById(t.getStoreId())
                    .map(s -> s.getName())
                    .orElse(null);
        }

        return new InvoiceTemplateDto.Response(
                t.getId(),
                t.getCode(),
                t.getName(),
                t.getPaperSize(),
                t.getStoreId(),
                storeName,
                t.getDocType(),
                t.getActive(),
                t.getDefaultTemplate(),
                t.getSystemTemplate(),
                t.getVersion(),
                t.getConfigJson(),
                t.getCreatedAt(),
                t.getUpdatedAt()
        );
    }

    private InvoiceTemplateDto.ResolvedTemplate toResolved(InvoiceTemplate t, String source) {
        return new InvoiceTemplateDto.ResolvedTemplate(
                t.getId(),
                t.getCode(),
                t.getName(),
                t.getPaperSize(),
                t.getDocType(),
                t.getVersion(),
                t.getConfigJson(),
                source
        );
    }
}
