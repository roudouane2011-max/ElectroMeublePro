package com.electrofurniture.retail.invoices;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public class InvoiceTemplateDto {

    public record Response(
            Long id,
            String code,
            String name,
            String paperSize,
            java.util.UUID storeId,
            String storeName,
            String docType,
            Boolean active,
            Boolean defaultTemplate,
            Boolean systemTemplate,
            Integer version,
            String configJson,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record Request(
            @NotBlank(message = "رمز القالب مطلوب")
            String code,

            @NotBlank(message = "اسم القالب مطلوب")
            String name,

            String paperSize,
            java.util.UUID storeId,
            String docType,
            Boolean active,
            Boolean defaultTemplate,
            @NotBlank(message = "تكوين القالب مطلوب")
            String configJson
    ) {}

    public record ResolvedTemplate(
            Long id,
            String code,
            String name,
            String paperSize,
            String docType,
            Integer version,
            String configJson,
            String resolutionSource // "STORE", "DOC_TYPE", "GLOBAL_DEFAULT", "SYSTEM_FALLBACK"
    ) {}
}
