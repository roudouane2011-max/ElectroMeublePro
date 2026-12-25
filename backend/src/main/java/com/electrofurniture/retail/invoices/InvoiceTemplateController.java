package com.electrofurniture.retail.invoices;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/invoice-templates", "/api/invoice-templates"})
public class InvoiceTemplateController {

    private final InvoiceTemplateService templateService;

    public InvoiceTemplateController(InvoiceTemplateService templateService) {
        this.templateService = templateService;
    }

    @GetMapping
    public List<InvoiceTemplateDto.Response> list(
            @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        return templateService.listAll(activeOnly);
    }

    @GetMapping("/{id}")
    public InvoiceTemplateDto.Response get(@PathVariable Long id) {
        return templateService.get(id);
    }

    @GetMapping("/resolve")
    public InvoiceTemplateDto.ResolvedTemplate resolve(
            @RequestParam(required = false) java.util.UUID storeId,
            @RequestParam(defaultValue = "SALE") String docType
    ) {
        return templateService.resolveTemplate(storeId, docType);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InvoiceTemplateDto.Response create(
            @Valid @RequestBody InvoiceTemplateDto.Request req
    ) {
        return templateService.create(req);
    }

    @PutMapping("/{id}")
    public InvoiceTemplateDto.Response update(
            @PathVariable Long id,
            @Valid @RequestBody InvoiceTemplateDto.Request req
    ) {
        return templateService.update(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        templateService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/set-default")
    public ResponseEntity<Void> setDefault(@PathVariable Long id) {
        templateService.setDefault(id);
        return ResponseEntity.ok().build();
    }
}
