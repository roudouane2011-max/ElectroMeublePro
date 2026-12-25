package com.electrofurniture.desktop.core.print;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.oned.Code128Writer;
import com.google.zxing.qrcode.QRCodeWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.Desktop;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Generates an invoice HTML file (A4 or 80mm) matching the exact high-standard
 * visual designer template for ElectroMeuble Pro (appliances, furniture, electronics).
 * Reliable, offline, with barcodes, QR verification, serial numbers, warranty badges & Algerian Dinar Tafqeet.
 */
public final class InvoicePrintService {

    private static final Logger log = LoggerFactory.getLogger(InvoicePrintService.class);
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private InvoicePrintService() {}

    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
    // PUBLIC ENTRY POINTS
    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•

    public static void printA4(String saleId) {
        fetchAndPrint(saleId, true);
    }

    public static void print80mm(String saleId) {
        fetchAndPrint(saleId, false);
    }

    public static void previewSampleA4(JsonNode store) {
        try {
            JsonNode sampleSale = createSampleSale();
            String html = buildA4Html(sampleSale, store);
            openHtmlInBrowser(html, "sample-A4");
        } catch (Exception e) {
            log.error("Sample A4 preview failed: {}", e.getMessage(), e);
        }
    }

    public static void previewSample80mm(JsonNode store) {
        try {
            JsonNode sampleSale = createSampleSale();
            String html = build80mmHtml(sampleSale, store);
            openHtmlInBrowser(html, "sample-80mm");
        } catch (Exception e) {
            log.error("Sample 80mm preview failed: {}", e.getMessage(), e);
        }
    }

    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
    // SAMPLE ELECTRO-MEUBLE SALE GENERATOR
    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•

    public static JsonNode createSampleSale() {
        ObjectMapper mapper = new ObjectMapper();
        ObjectNode sale = mapper.createObjectNode();
        sale.put("invoiceNumber", "EM-FV-2026-0042");
        sale.put("saleDate", Instant.now().toString());
        sale.put("sellerUsername", "Ø£Ø­Ù…Ø¯ (Ø§Ù„Ù…Ø³Ø¤ÙˆÙ„)");
        sale.put("customerName", "Ø§Ù„Ø³ÙŠØ¯: Ù…Ø­Ù…Ø¯ Ø¨Ù† Ø¹Ù„ÙŠ Ø§Ù„ØªÙˆØ§ØªÙŠ");
        sale.put("customerPhone", "0550 98 76 54");
        sale.put("customerAddress", "Ø­ÙŠ Ø§Ù„Ù†Ø®ÙŠÙ„ØŒ Ø§Ù„Ù…Ù†ÙŠØ¹Ø© - ÙˆÙ„Ø§ÙŠØ© Ø§Ù„Ù…Ù†ÙŠØ¹Ø©");
        sale.put("customerNif", "001984251609123");
        sale.put("saleType", "CASH");
        sale.put("paymentStatus", "PAID");
        sale.put("subtotal", 400000);
        sale.put("discountAmount", 7000);
        sale.put("taxAmount", 0);
        sale.put("deliveryFee", 0);
        sale.put("grandTotal", 393000);
        sale.put("amountPaid", 393000);
        sale.put("amountRemaining", 0);

        ArrayNode items = mapper.createArrayNode();

        ObjectNode item1 = mapper.createObjectNode();
        item1.put("productNameAr", "Ø«Ù„Ø§Ø¬Ø© ÙƒÙˆÙ†Ø¯ÙˆØ± 480 Ù„ØªØ± NoFrost Ø±Ù…Ø§Ø¯ÙŠ Ø¥Ù†ÙØ±ØªØ±");
        item1.put("productSku", "CND-RF-480");
        item1.put("serialNumber", "CND-RF-2026-98124");
        item1.put("warrantyPeriod", "24 Ø´Ù‡Ø±");
        item1.put("quantity", 1);
        item1.put("unitPrice", 78000);
        item1.put("discount", 2000);
        item1.put("lineTotal", 76000);
        items.add(item1);

        ObjectNode item2 = mapper.createObjectNode();
        item2.put("productNameAr", "ØºØ³Ø§Ù„Ø© Ù…Ù„Ø§Ø¨Ø³ Ø³Ø§Ù…Ø³ÙˆÙ†Ø¬ 9 ÙƒØº EcoBubble Ø¯ÙŠØ¬ÙŠØªØ§Ù„ Ø¥Ù†ÙØ±ØªØ±");
        item2.put("productSku", "SMG-WM-9KG");
        item2.put("serialNumber", "SMG-WM-2026-55410");
        item2.put("warrantyPeriod", "24 Ø´Ù‡Ø±");
        item2.put("quantity", 1);
        item2.put("unitPrice", 85000);
        item2.put("discount", 0);
        item2.put("lineTotal", 85000);
        items.add(item2);

        ObjectNode item3 = mapper.createObjectNode();
        item3.put("productNameAr", "ØªÙ„ÙØ²ÙŠÙˆÙ† Ø°ÙƒÙŠ Ø¥Ù„ Ø¬ÙŠ 55 Ø¨ÙˆØµØ© 4K UHD Smart ThinQ AI");
        item3.put("productSku", "LG-TV-55");
        item3.put("serialNumber", "LG-TV-2026-11782");
        item3.put("warrantyPeriod", "12 Ø´Ù‡Ø±");
        item3.put("quantity", 1);
        item3.put("unitPrice", 92000);
        item3.put("discount", 0);
        item3.put("lineTotal", 92000);
        items.add(item3);

        ObjectNode item4 = mapper.createObjectNode();
        item4.put("productNameAr", "ØµØ§Ù„ÙˆÙ† ØªØ±ÙƒÙŠ Ù…ÙˆØ¯ÙŠÙ„ Ø¥Ø³Ø·Ù†Ø¨ÙˆÙ„ ÙØ§Ø®Ø± 7 Ù…Ù‚Ø§Ø¹Ø¯ (Ù‚Ù…Ø§Ø´ Ù…Ø¶Ø§Ø¯ Ù„Ù„Ø¨Ù‚Ø¹)");
        item4.put("productSku", "SLN-TRK-7");
        item4.put("serialNumber", "SLN-TRK-8891");
        item4.put("warrantyPeriod", "36 Ø´Ù‡Ø±");
        item4.put("quantity", 1);
        item4.put("unitPrice", 145000);
        item4.put("discount", 5000);
        item4.put("lineTotal", 140000);
        items.add(item4);

        sale.set("items", items);
        return sale;
    }

    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
    // FETCH â€” Parallel loading of sale + store
    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•

    private static void fetchAndPrint(String saleId, boolean a4) {
        try {
            JsonNode sale = ApiClient.getInstance().get("/api/v1/sales/" + saleId, JsonNode.class);
            if (sale == null) {
                log.warn("Sale not found: {}", saleId);
                return;
            }
            JsonNode store = null;
            try {
                store = ApiClient.getInstance().get("/api/v1/store/me", JsonNode.class);
            } catch (Exception e) {
                log.warn("Store fetch failed: {}", e.getMessage());
            }
            String html = a4 ? buildA4Html(sale, store) : build80mmHtml(sale, store);
            openHtmlInBrowser(html, sale.path("invoiceNumber").asText("invoice"));
        } catch (Exception e) {
            log.error("Print failed for sale {}: {}", saleId, e.getMessage(), e);
        }
    }

    private static void openHtmlInBrowser(String html, String baseName) throws Exception {
        File temp = File.createTempFile("invoice-" + baseName + "-", ".html");
        Files.write(temp.toPath(), html.getBytes(StandardCharsets.UTF_8));
        temp.deleteOnExit();
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            Desktop.getDesktop().browse(temp.toURI());
        } else {
            log.warn("Desktop browse not supported â€” HTML saved at: {}", temp.getAbsolutePath());
        }
    }

    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
    // MODERN A4 HTML BUILDER (MATCHING INVOICE DESIGNER STYLE)
    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•

    public static String buildA4Html(JsonNode sale, JsonNode store) {
        String storeName = text(store, "name", "Ø¥Ù„ÙƒØªØ±Ùˆ Ø£Ø«Ø§Ø« Ø¨Ø±ÙÙˆ (ElectroMeuble Pro)");
        String storePhone = text(store, "phone", "0660 12 34 56 / 029 54 12 34");
        String storeAddress = text(store, "address", "Ø­ÙŠ Ø§Ù„Ù†ØµØ±ØŒ Ø§Ù„Ù…Ù†ÙŠØ¹Ø© - Ø§Ù„Ø¬Ø²Ø§Ø¦Ø±");
        String storeTaxId = text(store, "taxId", "001847012345678");
        String logoUrl = text(store, "logoUrl", "");

        JsonNode settings = store != null ? store.path("settings") : null;
        String storeRc = text(settings, "rc", "47/00-1234567B18");
        String storeNis = text(settings, "nis", "001847012345678");
        String storeAi = text(settings, "ai", "47011234567");
        String storeBank = text(settings, "bankDetails", "BNA: 001 00234 1234567890 12 / CCP: 1234567 ClÃ© 89");
        String storeManager = text(settings, "managerName", "Ø¨Ù† Ø¹ÙŠØ³Ù‰ Ù…Ø­Ù…Ø¯");
        String storeActivity = text(settings, "activity", "Ø¨ÙŠØ¹ ÙˆØªÙˆØ²ÙŠØ¹ Ø§Ù„Ø£Ø¬Ù‡Ø²Ø© Ø§Ù„ÙƒÙ‡Ø±ÙˆÙ…Ù†Ø²Ù„ÙŠØ©ØŒ Ø§Ù„Ø£Ø«Ø§Ø« Ø§Ù„Ù…Ù†Ø²Ù„ÙŠ ÙˆØ§Ù„Ù…ÙƒØªØ¨ÙŠØŒ ÙˆØ§Ù„ØªØ¬Ù‡ÙŠØ²Ø§Øª Ø§Ù„Ø¥Ù„ÙƒØªØ±ÙˆÙ†ÙŠØ©");

        String invoiceNumber = text(sale, "invoiceNumber", "EM-FV-2026-0001");
        String saleDate = fmtDate(text(sale, "saleDate", ""));
        String seller = text(sale, "sellerUsername", "Ø§Ù„Ù…Ø³Ø¤ÙˆÙ„");
        String customer = text(sale, "customerName", "Ø¹Ù…ÙŠÙ„ Ù†Ù‚Ø¯ÙŠ (Comptoir)");
        String customerPhone = text(sale, "customerPhone", "");
        String customerAddress = text(sale, "customerAddress", "");
        String customerNif = text(sale, "customerNif", "");
        String saleType = text(sale, "saleType", "CASH");
        String paymentStatus = text(sale, "paymentStatus", "PAID");

        BigDecimal subtotal = dec(sale, "subtotal");
        BigDecimal discount = dec(sale, "discountAmount");
        BigDecimal tax = dec(sale, "taxAmount");
        BigDecimal delivery = dec(sale, "deliveryFee");
        BigDecimal total = dec(sale, "grandTotal");
        BigDecimal paid = dec(sale, "amountPaid");
        BigDecimal remaining = dec(sale, "amountRemaining");

        // QR Code for document verification
        String qrPayload = "INV:" + invoiceNumber + "|DATE:" + saleDate + "|TOT:" + fmt(total) + "|RC:" + storeRc;
        String qrDataUri = generateQrDataUri(qrPayload, 80);

        // Barcode Code128
        String barcodeDataUri = generateBarcodeDataUri(invoiceNumber, 180, 45);

        // Tafqeet in Algerian Dinars
        String tafqeetText = tafqeetDZ(total);

        // Items Table
        StringBuilder itemsHtml = new StringBuilder();
        int idx = 1;
        if (sale.has("items") && sale.get("items").isArray()) {
            for (JsonNode it : sale.get("items")) {
                String name = text(it, "productNameAr", text(it, "productSku", "Ù…Ù†ØªØ¬ ÙƒÙ‡Ø±ÙˆÙ…Ù†Ø²Ù„ / Ø£Ø«Ø§Ø«"));
                String sku = text(it, "productSku", "â€”");
                String sn = text(it, "serialNumber", "");
                String warranty = text(it, "warrantyPeriod", "24 Ø´Ù‡Ø±");
                int qty = it.path("quantity").asInt(1);
                BigDecimal price = dec(it, "unitPrice");
                BigDecimal lineDisc = dec(it, "discount");
                BigDecimal lineTotal = dec(it, "lineTotal");

                String snHtml = !sn.isBlank()
                        ? "<div style=\"font-size:10.5px; color:#0284c7; font-family:'Almarai'; margin-top:2px;\"><b>S/N:</b> " + esc(sn) + "</div>"
                        : "";
                String warrantyHtml = !warranty.isBlank()
                        ? "<div style=\"font-size:10px; color:#059669; font-weight:700; margin-top:1px;\">ðŸ›¡ï¸ Ø§Ù„Ø¶Ù…Ø§Ù†: " + esc(warranty) + "</div>"
                        : "";

                itemsHtml.append("<tr>")
                        .append("<td style=\"text-align:center; font-family:'Almarai'; font-weight:700;\">").append(idx++).append("</td>")
                        .append("<td style=\"text-align:center; font-family:'Almarai'; font-size:11px;\">").append(esc(sku)).append("</td>")
                        .append("<td>")
                        .append("<strong style=\"color:#0f172a;\">").append(esc(name)).append("</strong>")
                        .append(snHtml)
                        .append(warrantyHtml)
                        .append("</td>")
                        .append("<td style=\"text-align:center; font-weight:700; font-family:'Almarai';\">").append(qty).append("</td>")
                        .append("<td style=\"text-align:center; font-family:'Almarai';\">").append(fmt(price)).append("</td>")
                        .append("<td style=\"text-align:center; font-family:'Almarai'; color:").append(lineDisc.compareTo(BigDecimal.ZERO) > 0 ? "#b91c1c" : "#64748b").append(";\">")
                        .append(lineDisc.compareTo(BigDecimal.ZERO) > 0 ? fmt(lineDisc) : "0.00").append("</td>")
                        .append("<td style=\"text-align:center; font-weight:700; font-family:'Almarai'; color:#0f172a;\">").append(fmt(lineTotal)).append("</td>")
                        .append("</tr>");
            }
        }

        // Installment Details if applicable
        String installmentBlock = "";
        if ("INSTALLMENT".equals(saleType)) {
            String contractId = text(sale, "creditContractId", "CR-2026-001");
            installmentBlock = "<div style=\"background:#eff6ff; border:1px solid #bfdbfe; border-radius:8px; padding:10px 14px; margin-bottom:12px;\">" +
                    "<div style=\"font-weight:800; color:#1e40af; margin-bottom:6px; font-size:12.5px;\">ðŸ“‹ ØªÙØ§ØµÙŠÙ„ Ø¹Ù‚Ø¯ Ø§Ù„Ø¨ÙŠØ¹ Ø¨Ø§Ù„ØªÙ‚Ø³ÙŠØ· ÙˆØ§Ù„Ø§Ø¦ØªÙ…Ø§Ù† Ø§Ù„Ù…Ø¹ØªÙ…Ø¯</div>" +
                    "<div style=\"display:grid; grid-template-columns: 1fr 1fr 1fr; gap:8px; font-size:11.5px;\">" +
                    "<div><span>Ø§Ù„Ø¯ÙØ¹Ø© Ø§Ù„Ø£ÙˆÙ„Ù‰ Ø§Ù„Ù…Ø³ØªÙ„Ù…Ø©:</span> <b style=\"color:#15803d;\">" + fmt(paid) + " Ø¯Ø¬</b></div>" +
                    "<div><span>Ø§Ù„Ù…Ø¨Ù„Øº Ø§Ù„Ù…ØªØ¨Ù‚ÙŠ Ø¨Ø§Ù„Ø£Ù‚Ø³Ø§Ø·:</span> <b style=\"color:#b91c1c;\">" + fmt(remaining) + " Ø¯Ø¬</b></div>" +
                    "<div><span>Ø±Ù‚Ù… Ø§Ù„Ø¹Ù‚Ø¯ Ø§Ù„Ù…Ø±Ø¬Ø¹ÙŠ:</span> <b>" + esc(contractId) + "</b></div>" +
                    "</div>" +
                    "</div>";
        }

        String statusLabel = switch (paymentStatus) {
            case "PAID" -> "Ù…Ø¯ÙÙˆØ¹Ø© Ø¨Ø§Ù„ÙƒØ§Ù…Ù„";
            case "PARTIAL" -> "Ù…Ø¯ÙÙˆØ¹Ø© Ø¬Ø²Ø¦ÙŠØ§Ù‹";
            case "UNPAID" -> "ØºÙŠØ± Ù…Ø¯ÙÙˆØ¹Ø©";
            case "INSTALLMENT" -> "Ø¹Ù‚Ø¯ ØªÙ‚Ø³ÙŠØ·";
            default -> paymentStatus;
        };

        String rightLogoHtml = "";
        String leftLogoHtml = "";
        if (!logoUrl.isBlank()) {
            rightLogoHtml = "<img src=\"" + esc(logoUrl) + "\" alt=\"Logo Right\" style=\"max-height:75px; max-width:120px; object-fit:contain;\">";
            leftLogoHtml = "<img src=\"" + esc(logoUrl) + "\" alt=\"Logo Left\" style=\"max-height:75px; max-width:120px; object-fit:contain; transform:scaleX(-1);\">";
        }

        return "<!DOCTYPE html>\n" +
                "<html dir=\"rtl\" lang=\"ar\">\n" +
                "<head>\n" +
                "<meta charset=\"UTF-8\">\n" +
                "<title>ÙØ§ØªÙˆØ±Ø© " + esc(invoiceNumber) + " â€” " + esc(storeName) + "</title>\n" +
                "<link rel=\"preconnect\" href=\"https://fonts.googleapis.com\">\n" +
                "<link rel=\"preconnect\" href=\"https://fonts.gstatic.com\" crossorigin>\n" +
                "<link href=\"https://fonts.googleapis.com/css2?family=Tajawal:wght@400;500;700;800;900&display=swap\" rel=\"stylesheet\">\n" +
                "<style>\n" +
                A4_STYLES +
                "</style>\n" +
                "</head>\n" +
                "<body onload=\"window.print()\">\n" +
                "<div class=\"modern-a4-sheet\">\n" +

                "  <!-- Header: Symmetrical Logos & Legal Tax Details -->\n" +
                "  <div class=\"modern-a4-header\">\n" +
                "    <div class=\"header-logo-box\">" + rightLogoHtml + "</div>\n" +
                "    <div class=\"header-center-info\">\n" +
                "      <div class=\"store-name-title\">" + esc(storeName) + "</div>\n" +
                "      <div class=\"store-activity-sub\">" + esc(storeActivity) + "</div>\n" +
                "      <div class=\"store-tax-ids-row\">\n" +
                "        <span>RC : <strong>" + esc(storeRc) + "</strong></span>\n" +
                "        <span style=\"color:#cbd5e1;\">|</span>\n" +
                "        <span>NIF : <strong>" + esc(storeTaxId) + "</strong></span>\n" +
                "      </div>\n" +
                "      <div class=\"store-tax-ids-row\">\n" +
                "        <span>NIS : <strong>" + esc(storeNis) + "</strong></span>\n" +
                "        <span style=\"color:#cbd5e1;\">|</span>\n" +
                "        <span>AI : <strong>" + esc(storeAi) + "</strong></span>\n" +
                "      </div>\n" +
                "      <div class=\"store-contacts-row\">\n" +
                "        <div>ðŸ“ " + esc(storeAddress) + "</div>\n" +
                "        <div>ðŸ“ž <span style=\"font-family:'Almarai'; font-weight:700;\">" + esc(storePhone) + "</span></div>\n" +
                "      </div>\n" +
                "    </div>\n" +
                "    <div class=\"header-logo-box\">" + leftLogoHtml + "</div>\n" +
                "  </div>\n" +

                "  <!-- Blue Accent Divider -->\n" +
                "  <div class=\"accent-line\"></div>\n" +

                "  <!-- Title Capsule & Date Row -->\n" +
                "  <div class=\"modern-a4-title-row\">\n" +
                "    <div class=\"modern-a4-title-center-capsule\">\n" +
                "      <span>ÙØ§ØªÙˆØ±Ø© Ø¨ÙŠØ¹ ÙˆØªØ¬Ù‡ÙŠØ²Ø§Øª Ø±Ù‚Ù… :</span>\n" +
                "      <span style=\"font-family:'Almarai'; letter-spacing:0.5px;\">" + esc(invoiceNumber) + "</span>\n" +
                "    </div>\n" +
                "    <div class=\"modern-a4-date-left-box\">\n" +
                "      <span>ðŸ“… Ø§Ù„ØªØ§Ø±ÙŠØ® :</span>\n" +
                "      <span style=\"font-family:'Almarai'; font-size:13px; font-weight:800;\">" + esc(saleDate) + "</span>\n" +
                "      <span style=\"display:inline-block; margin-right:8px; padding:2px 8px; background:#dcfce7; color:#15803d; border-radius:4px; font-size:11px;\">" + esc(statusLabel) + "</span>\n" +
                "    </div>\n" +
                "  </div>\n" +

                "  <!-- Customer Information Box with Embedded QR Code -->\n" +
                "  <div class=\"modern-a4-customer-box\">\n" +
                "    <div class=\"modern-a4-customer-header\">Ù…Ø¹Ù„ÙˆÙ…Ø§Øª Ø§Ù„Ø¹Ù…ÙŠÙ„ ÙˆØ§Ù„Ù…Ø´ØªØ±ÙŠ</div>\n" +
                "    <div class=\"modern-a4-customer-body\">\n" +
                "      <div style=\"line-height:1.8; flex:1;\">\n" +
                "        <div><strong>Ø§Ù„Ø§Ø³Ù… ÙˆØ§Ù„Ù„Ù‚Ø¨ / Ø§Ù„Ù…Ø¤Ø³Ø³Ø© :</strong> <span style=\"font-weight:800; color:#1e3a8a;\">" + esc(customer) + "</span></div>\n" +
                (customerAddress.isBlank() ? "" : "        <div><strong>Ø§Ù„Ø¹Ù†ÙˆØ§Ù† ÙˆØ§Ù„Ù…Ù‚Ø± :</strong> <span>" + esc(customerAddress) + "</span></div>\n") +
                (customerPhone.isBlank() ? "" : "        <div><strong>Ø§Ù„Ù‡Ø§ØªÙ :</strong> <span style=\"font-family:'Almarai'; font-weight:700;\">" + esc(customerPhone) + "</span></div>\n") +
                (customerNif.isBlank() ? "" : "        <div><strong>Ø§Ù„Ø±Ù‚Ù… Ø§Ù„Ø¬Ø¨Ø§Ø¦ÙŠ (NIF) :</strong> <span style=\"font-family:'Almarai';\">" + esc(customerNif) + "</span></div>\n") +
                "        <div><strong>Ø§Ù„Ø¨Ø§Ø¦Ø¹ / Ø§Ù„Ù…Ø­Ø·Ø© :</strong> <span>" + esc(seller) + "</span></div>\n" +
                "      </div>\n" +
                "      <div style=\"text-align:center; padding-right:16px;\">\n" +
                (!qrDataUri.isBlank() ? "        <img src=\"" + qrDataUri + "\" alt=\"QR Verification\" style=\"width:68px; height:68px; border:1px solid #cbd5e1; border-radius:4px; padding:2px; background:#fff;\">\n" : "") +
                "      </div>\n" +
                "    </div>\n" +
                "  </div>\n" +

                "  <!-- Products Table with S/N and Warranty Badges -->\n" +
                "  <table class=\"modern-a4-table\">\n" +
                "    <thead>\n" +
                "      <tr>\n" +
                "        <th style=\"width:36px; text-align:center;\">Ù…</th>\n" +
                "        <th style=\"width:95px; text-align:center;\">Ø§Ù„Ø±Ù…Ø²</th>\n" +
                "        <th>ØªØ¹ÙŠÙŠÙ† Ø§Ù„Ø¬Ù‡Ø§Ø² / Ø§Ù„ØµÙ†Ù (Ù…Ø¹ Ø§Ù„Ø±Ù‚Ù… Ø§Ù„ØªØ³Ù„Ø³Ù„ÙŠ ÙˆØ§Ù„Ø¶Ù…Ø§Ù†)</th>\n" +
                "        <th style=\"width:65px; text-align:center;\">Ø§Ù„ÙƒÙ…ÙŠØ©</th>\n" +
                "        <th style=\"width:100px; text-align:center;\">Ø³Ø¹Ø± Ø§Ù„ÙˆØ­Ø¯Ø©</th>\n" +
                "        <th style=\"width:80px; text-align:center;\">Ø§Ù„Ø®ØµÙ…</th>\n" +
                "        <th style=\"width:110px; text-align:center;\">Ø§Ù„Ù…Ø¬Ù…ÙˆØ¹</th>\n" +
                "      </tr>\n" +
                "    </thead>\n" +
                "    <tbody>\n" +
                itemsHtml +
                "    </tbody>\n" +
                "  </table>\n" +

                installmentBlock +

                "  <!-- Financial Summary & Tafqeet Breakdown -->\n" +
                "  <div class=\"modern-a4-summary-grid\">\n" +
                "    <div class=\"modern-a4-summary-card\">\n" +
                "      <div class=\"sum-row\"><span>Ø§Ù„Ù…Ø¬Ù…ÙˆØ¹ Ø§Ù„ÙØ±Ø¹ÙŠ (Hors Taxe)</span><span style=\"font-family:'Almarai'; font-weight:700;\">" + fmt(subtotal) + " Ø¯Ø¬</span></div>\n" +
                (discount.compareTo(BigDecimal.ZERO) > 0 ? "      <div class=\"sum-row\" style=\"color:#b91c1c;\"><span>Ø§Ù„Ø®ØµÙ… Ø§Ù„ØªØ¬Ø§Ø±ÙŠ Ø§Ù„Ù…Ù…Ù†ÙˆØ­</span><span style=\"font-family:'Almarai'; font-weight:700;\">âˆ’ " + fmt(discount) + " Ø¯Ø¬</span></div>\n" : "") +
                (tax.compareTo(BigDecimal.ZERO) > 0 ? "      <div class=\"sum-row\"><span>Ø§Ù„Ø¶Ø±ÙŠØ¨Ø© (TVA)</span><span style=\"font-family:'Almarai'; font-weight:700;\">" + fmt(tax) + " Ø¯Ø¬</span></div>\n" : "") +
                (delivery.compareTo(BigDecimal.ZERO) > 0 ? "      <div class=\"sum-row\"><span>Ù…ØµØ§Ø±ÙŠÙ Ø§Ù„ØªÙˆØµÙŠÙ„ ÙˆØ§Ù„ØªØ±ÙƒÙŠØ¨</span><span style=\"font-family:'Almarai'; font-weight:700;\">" + fmt(delivery) + " Ø¯Ø¬</span></div>\n" : "") +
                "      <div class=\"sum-grand\">\n" +
                "        <span>Ø§Ù„Ø¥Ø¬Ù…Ø§Ù„ÙŠ Ø§Ù„Ù†Ù‡Ø§Ø¦ÙŠ (TTC)</span>\n" +
                "        <span style=\"font-family:'Almarai';\">" + fmt(total) + " Ø¯Ø¬</span>\n" +
                "      </div>\n" +
                "    </div>\n" +

                "    <div class=\"modern-a4-summary-card\" style=\"display:flex; flex-direction:column; justify-content:space-between;\">\n" +
                "      <div>\n" +
                "        <div style=\"display:flex; justify-content:space-between; margin-bottom:6px; font-size:12px;\">\n" +
                "          <strong style=\"color:#0f172a;\">Ø§Ù„Ù…Ø¨Ù„Øº Ø§Ù„Ù…Ø³Ø¯Ø¯ Ù†Ù‚Ø¯Ø§Ù‹ / ØªØ­ÙˆÙŠÙ„ :</strong>\n" +
                "          <span style=\"font-family:'Almarai'; font-weight:800; font-size:13px; color:#15803d;\">" + fmt(paid) + " Ø¯Ø¬</span>\n" +
                "        </div>\n" +
                (remaining.compareTo(BigDecimal.ZERO) > 0 ? "        <div style=\"display:flex; justify-content:space-between; margin-bottom:6px; font-size:12px;\">\n" +
                        "          <strong style=\"color:#b91c1c;\">Ø§Ù„Ù…Ø¨Ù„Øº Ø§Ù„Ù…ØªØ¨Ù‚ÙŠ Ø¨Ø°Ù…Ø© Ø§Ù„Ø¹Ù…ÙŠÙ„ :</strong>\n" +
                        "          <span style=\"font-family:'Almarai'; font-weight:800; font-size:13px; color:#b91c1c;\">" + fmt(remaining) + " Ø¯Ø¬</span>\n" +
                        "        </div>\n" : "") +
                "      </div>\n" +
                "      <div style=\"border-top:1px dashed #bfdbfe; padding-top:6px; margin-top:8px;\">\n" +
                "        <div style=\"font-size:11px; font-weight:800; color:#1e3a8a; margin-bottom:2px;\">Ø§Ù„Ù…Ø¨Ù„Øº Ø¨Ø§Ù„Ø£Ø­Ø±Ù Ø¨Ø§Ù„Ø¯ÙŠÙ†Ø§Ø± Ø§Ù„Ø¬Ø²Ø§Ø¦Ø±ÙŠ :</div>\n" +
                "        <div style=\"font-size:11.5px; font-weight:700; color:#0f172a; line-height:1.5;\">" + esc(tafqeetText) + "</div>\n" +
                "      </div>\n" +
                "    </div>\n" +
                "  </div>\n" +

                "  <!-- Bottom Cards: Barcode & Home Appliances Warranty Terms (SAV) -->\n" +
                "  <div class=\"modern-a4-bottom-cards\">\n" +
                "    <div class=\"modern-a4-bottom-card\" style=\"display:flex; align-items:center; justify-content:center;\">\n" +
                (!barcodeDataUri.isBlank() ? "      <img src=\"" + barcodeDataUri + "\" alt=\"Barcode\" style=\"max-width:180px; height:45px; object-fit:contain;\">\n" : "") +
                "    </div>\n" +
                "    <div class=\"modern-a4-bottom-card\">\n" +
                "      <div style=\"font-weight:800; color:#1e3a8a; font-size:11px; margin-bottom:3px;\">ðŸ›ï¸ Ø´Ø±ÙˆØ· Ø§Ù„Ø¶Ù…Ø§Ù† ÙˆØ®Ø¯Ù…Ø© Ù…Ø§ Ø¨Ø¹Ø¯ Ø§Ù„Ø¨ÙŠØ¹ (SAV) Ù„Ù„Ø£Ø¬Ù‡Ø²Ø© ÙˆØ§Ù„Ø£Ø«Ø§Ø« :</div>\n" +
                "      <div style=\"color:#475569; font-size:10px; line-height:1.5;\">\n" +
                "        <div>â€¢ Ø§Ù„Ø¶Ù…Ø§Ù† ÙŠØºØ·ÙŠ Ø¹ÙŠÙˆØ¨ Ø§Ù„ØªØµÙ†ÙŠØ¹ Ø·ÙŠÙ„Ø© Ø§Ù„Ù…Ø¯Ø© Ø§Ù„Ù…Ø­Ø¯Ø¯Ø© Ù„ÙƒÙ„ Ø¬Ù‡Ø§Ø² Ø¨Ù…Ø±Ø§ÙƒØ² Ø§Ù„ØµÙŠØ§Ù†Ø© Ø§Ù„Ù…Ø¹ØªÙ…Ø¯Ø© (SAV).</div>\n" +
                "        <div>â€¢ Ù„Ø§ ÙŠØ´Ù…Ù„ Ø§Ù„Ø¶Ù…Ø§Ù† Ø§Ù„ÙƒØ³Ø± Ø£Ùˆ Ø§Ù„Ø£Ø¹Ø·Ø§Ù„ Ø§Ù„Ù†Ø§ØªØ¬Ø© Ø¹Ù† ØªØ°Ø¨Ø°Ø¨ Ø§Ù„ØªÙŠØ§Ø± Ø§Ù„ÙƒÙ‡Ø±Ø¨Ø§Ø¦ÙŠ Ø£Ùˆ Ø§Ù„ØµÙŠØ§Ù†Ø© Ø§Ù„Ø®Ø§Ø±Ø¬ÙŠØ©.</div>\n" +
                "        <div>â€¢ Ø¥Ø­Ø¶Ø§Ø± Ø£ØµÙ„ Ø§Ù„ÙØ§ØªÙˆØ±Ø© ÙˆØ¨Ø·Ø§Ù‚Ø© Ø§Ù„Ø¶Ù…Ø§Ù† Ø¥Ù„Ø²Ø§Ù…ÙŠ Ø¹Ù†Ø¯ Ø·Ù„Ø¨ Ø§Ù„ØµÙŠØ§Ù†Ø© Ø£Ùˆ Ø§Ù„Ø§Ø³ØªØ¨Ø¯Ø§Ù„.</div>\n" +
                "      </div>\n" +
                "    </div>\n" +
                "  </div>\n" +

                "  <!-- Bank & CCP Details -->\n" +
                (!storeBank.isBlank() ? "  <div class=\"modern-a4-bank-line-footer\">\n" +
                        "    <span style=\"font-weight:800; color:#166534;\">ðŸ’³ Ù…Ø¹Ù„ÙˆÙ…Ø§Øª Ø§Ù„Ø­Ø³Ø§Ø¨ Ø§Ù„Ø¨Ù†ÙƒÙŠ ÙˆØ§Ù„Ø¨Ø±ÙŠØ¯ÙŠ Ø§Ù„Ø¬Ø§Ø±ÙŠ :</span>\n" +
                        "    <span><strong>" + esc(storeBank) + "</strong></span>\n" +
                        "  </div>\n" : "") +

                "  <!-- Footer: Customer Signature & Store Stamp -->\n" +
                "  <div class=\"modern-a4-footer\">\n" +
                "    <div class=\"signature-box\">\n" +
                "      <div>ØªÙˆÙ‚ÙŠØ¹ ÙˆØ§Ø³ØªÙ„Ø§Ù… Ø§Ù„Ø¹Ù…ÙŠÙ„ (Ø§Ø³ØªÙ„Ù…Øª Ø¨Ø­Ø§Ù„Ø© Ø¬ÙŠØ¯Ø©) :</div>\n" +
                "      <div class=\"stamp-space\">Ø§Ù„ØªÙˆÙ‚ÙŠØ¹ : ____________________</div>\n" +
                "    </div>\n" +
                "    <div style=\"text-align:center; font-size:11px; color:#64748b; max-width:280px;\">\n" +
                "      <div>ÙˆØ«ÙŠÙ‚Ø© Ø¨ÙŠØ¹ ÙˆØªØ¬Ù‡ÙŠØ²Ø§Øª ÙƒÙ‡Ø±ÙˆÙ…Ù†Ø²Ù„ÙŠØ© ÙˆØ£Ø«Ø§Ø« Ù…Ø­Ø±Ø±Ø© Ø¨Ø§Ù„Ø¯ÙŠÙ†Ø§Ø± Ø§Ù„Ø¬Ø²Ø§Ø¦Ø±ÙŠ</div>\n" +
                "      <div style=\"font-weight:800; color:#1e3a8a; margin-top:2px;\">Ø´ÙƒØ±Ø§Ù‹ Ù„Ø«Ù‚ØªÙƒÙ… ÙˆØ§Ø®ØªÙŠØ§Ø±ÙƒÙ… Ù„Ù†Ø§</div>\n" +
                "    </div>\n" +
                "    <div class=\"signature-box\">\n" +
                "      <div>Ø®ØªÙ… ÙˆØªÙˆÙ‚ÙŠØ¹ Ø¥Ø¯Ø§Ø±Ø© Ø§Ù„Ù…Ø¨ÙŠØ¹Ø§Øª Ø§Ù„Ù…Ø¹ØªÙ…Ø¯ :</div>\n" +
                (!storeManager.isBlank() ? "      <div style=\"font-size:11px; color:#1e3a8a; font-weight:800;\">Ø§Ù„Ù…Ø³ÙŠØ±: " + esc(storeManager) + "</div>\n" : "") +
                "      <div class=\"stamp-space\">Ø§Ù„Ø®ØªÙ… ÙˆØ§Ù„ØªÙˆÙ‚ÙŠØ¹ : _______________</div>\n" +
                "    </div>\n" +
                "  </div>\n" +

                "</div>\n" +
                "</body>\n" +
                "</html>\n";
    }

    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
    // THERMAL 80MM RECEIPT BUILDER (MATCHING DESIGNER)
    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•

    public static String build80mmHtml(JsonNode sale, JsonNode store) {
        String storeName = text(store, "name", "Ø¥Ù„ÙƒØªØ±Ùˆ Ø£Ø«Ø§Ø« Ø¨Ø±ÙÙˆ");
        String storePhone = text(store, "phone", "0660 12 34 56");
        String storeAddress = text(store, "address", "Ø­ÙŠ Ø§Ù„Ù†ØµØ±ØŒ Ø§Ù„Ù…Ù†ÙŠØ¹Ø©");
        String storeTaxId = text(store, "taxId", "");
        String logoUrl = text(store, "logoUrl", "");

        JsonNode settings = store != null ? store.path("settings") : null;
        String storeRc = text(settings, "rc", "");
        String legalFooter = text(settings, "legalFooter", "Ø§Ù„Ø¨Ø¶Ø§Ø¹Ø© Ø§Ù„Ù…Ø¨Ø§Ø¹Ø© ØªØ³ØªØ¨Ø¯Ù„ Ø®Ù„Ø§Ù„ 14 ÙŠÙˆÙ…Ø§Ù‹ Ù…Ø¹ Ø¥Ø­Ø¶Ø§Ø± Ø§Ù„ØªØ°ÙƒØ±Ø© ÙˆØ¨Ø·Ø§Ù‚Ø© Ø§Ù„Ø¶Ù…Ø§Ù† Ø§Ù„Ø£ØµÙ„ÙŠØ©.");

        String invoiceNumber = text(sale, "invoiceNumber", "EM-FV-2026-0001");
        String saleDate = fmtDate(text(sale, "saleDate", ""));
        String customer = text(sale, "customerName", "Ø²Ø¨ÙˆÙ† Ø¹Ø§Ø¨Ø±");
        String saleType = text(sale, "saleType", "CASH");

        BigDecimal subtotal = dec(sale, "subtotal");
        BigDecimal discount = dec(sale, "discountAmount");
        BigDecimal delivery = dec(sale, "deliveryFee");
        BigDecimal total = dec(sale, "grandTotal");
        BigDecimal paid = dec(sale, "amountPaid");
        BigDecimal remaining = dec(sale, "amountRemaining");

        StringBuilder items = new StringBuilder();
        if (sale.has("items") && sale.get("items").isArray()) {
            for (JsonNode it : sale.get("items")) {
                String name = text(it, "productNameAr", "Ù…Ù†ØªØ¬");
                String sn = text(it, "serialNumber", "");
                int qty = it.path("quantity").asInt(1);
                BigDecimal price = dec(it, "unitPrice");
                BigDecimal lineTotal = dec(it, "lineTotal");

                items.append("<div class=\"item\">")
                        .append("<div class=\"item-name\">").append(esc(name)).append("</div>");
                if (!sn.isBlank()) {
                    items.append("<div style=\"font-size:10px; color:#475569;\">S/N: ").append(esc(sn)).append("</div>");
                }
                items.append("<div class=\"item-line\">")
                        .append("<span>").append(qty).append(" Ã— ").append(fmt(price)).append("</span>")
                        .append("<b>").append(fmt(lineTotal)).append("</b>")
                        .append("</div>")
                        .append("</div>");
            }
        }

        String typeLabel = switch (saleType) {
            case "INSTALLMENT" -> "ØªÙ‚Ø³ÙŠØ·";
            case "CREDIT" -> "Ø¯ÙŠÙ†";
            default -> "Ù†Ù‚Ø¯ÙŠ";
        };

        String logoHtml = "";
        if (!logoUrl.isBlank()) {
            logoHtml = "  <div class=\"center\"><img src=\"" + esc(logoUrl) + "\" class=\"receipt-logo\" alt=\"Logo\" /></div>\n";
        }

        String taxLine = "";
        if (!storeRc.isBlank() || !storeTaxId.isBlank()) {
            taxLine = "  <div class=\"center sm\">" +
                    (!storeRc.isBlank() ? "RC: " + esc(storeRc) + " " : "") +
                    (!storeTaxId.isBlank() ? "NIF: " + esc(storeTaxId) : "") +
                    "</div>\n";
        }

        String qrPayload = "INV:" + invoiceNumber + "|TOT:" + fmt(total) + "|DATE:" + saleDate;
        String qrDataUri = generateQrDataUri(qrPayload, 60);

        return "<!DOCTYPE html>\n" +
                "<html dir=\"rtl\" lang=\"ar\">\n" +
                "<head>\n" +
                "<meta charset=\"UTF-8\">\n" +
                "<title>ØªØ°ÙƒØ±Ø© " + esc(invoiceNumber) + "</title>\n" +
                "<style>\n" +
                RECEIPT80_STYLES +
                "</style>\n" +
                "</head>\n" +
                "<body onload=\"window.print()\">\n" +
                "<div class=\"receipt\">\n" +
                logoHtml +
                "  <div class=\"center bold lg\">" + esc(storeName) + "</div>\n" +
                (storeAddress.isBlank() ? "" : "  <div class=\"center sm\">ðŸ“ " + esc(storeAddress) + "</div>\n") +
                (storePhone.isBlank() ? "" : "  <div class=\"center sm\">ðŸ“ž " + esc(storePhone) + "</div>\n") +
                taxLine +
                "  <div class=\"sep\"></div>\n" +
                "  <div class=\"row\"><span>Ø±Ù‚Ù…:</span><b>" + esc(invoiceNumber) + "</b></div>\n" +
                "  <div class=\"row\"><span>Ø§Ù„ØªØ§Ø±ÙŠØ®:</span><span>" + esc(saleDate) + "</span></div>\n" +
                "  <div class=\"row\"><span>Ø§Ù„Ø¹Ù…ÙŠÙ„:</span><b>" + esc(customer) + "</b></div>\n" +
                "  <div class=\"row\"><span>Ø§Ù„Ù†ÙˆØ¹:</span><span>" + esc(typeLabel) + "</span></div>\n" +
                "  <div class=\"sep\"></div>\n" +
                items +
                "  <div class=\"sep\"></div>\n" +
                "  <div class=\"row\"><span>Ø§Ù„Ù…Ø¬Ù…ÙˆØ¹:</span><b>" + fmt(subtotal) + "</b></div>\n" +
                (discount.compareTo(BigDecimal.ZERO) > 0 ? "  <div class=\"row\"><span>Ø§Ù„Ø®ØµÙ…:</span><b>âˆ’ " + fmt(discount) + "</b></div>\n" : "") +
                (delivery.compareTo(BigDecimal.ZERO) > 0 ? "  <div class=\"row\"><span>Ø§Ù„ØªÙˆØµÙŠÙ„:</span><b>" + fmt(delivery) + "</b></div>\n" : "") +
                "  <div class=\"sep-double\"></div>\n" +
                "  <div class=\"row bold lg\"><span>Ø§Ù„Ø¥Ø¬Ù…Ø§Ù„ÙŠ:</span><b>" + fmt(total) + " Ø¯Ø¬</b></div>\n" +
                "  <div class=\"row\"><span>Ø§Ù„Ù…Ø¯ÙÙˆØ¹:</span><b>" + fmt(paid) + "</b></div>\n" +
                (remaining.compareTo(BigDecimal.ZERO) > 0 ? "  <div class=\"row bold\"><span>Ø§Ù„Ù…ØªØ¨Ù‚ÙŠ:</span><b>" + fmt(remaining) + " Ø¯Ø¬</b></div>\n" : "") +
                "  <div class=\"sep\"></div>\n" +
                (!qrDataUri.isBlank() ? "  <div class=\"center\" style=\"margin:6px 0;\"><img src=\"" + qrDataUri + "\" style=\"width:50px; height:50px;\"></div>\n" : "") +
                "  <div class=\"center sm\">" + esc(legalFooter) + "</div>\n" +
                "  <div class=\"center sm bold\" style=\"margin-top: 3px;\">Ø´ÙƒØ±Ù‹Ø§ Ù„ØªØ¹Ø§Ù…Ù„ÙƒÙ… Ù…Ø¹Ù†Ø§</div>\n" +
                "</div>\n" +
                "</body>\n" +
                "</html>\n";
    }

    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
    // ALGERIAN DINAR TAFQEET ENGINE (ARABIC CURRENCY CONVERTER)
    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•

    public static String tafqeetDZ(BigDecimal amount) {
        if (amount == null) return "";
        long totalCents = amount.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).longValue();
        long dinars = totalCents / 100;
        long centimes = totalCents % 100;
        if (dinars == 0 && centimes == 0) return "ØµÙØ± Ø¯ÙŠÙ†Ø§Ø± Ø¬Ø²Ø§Ø¦Ø±ÙŠ";

        String words = "ÙÙ‚Ø· " + numberToWords(dinars) + " Ø¯ÙŠÙ†Ø§Ø± Ø¬Ø²Ø§Ø¦Ø±ÙŠ";
        if (centimes > 0) {
            words += " Ùˆ" + convertGroup((int) centimes) + " Ø³Ù†ØªÙŠÙ…Ø§Ù‹";
        }
        return words + " Ù„Ø§ ØºÙŠØ±";
    }

    private static String convertGroup(int n) {
        String[] ones = {"", "ÙˆØ§Ø­Ø¯", "Ø§Ø«Ù†Ø§Ù†", "Ø«Ù„Ø§Ø«Ø©", "Ø£Ø±Ø¨Ø¹Ø©", "Ø®Ù…Ø³Ø©", "Ø³ØªØ©", "Ø³Ø¨Ø¹Ø©", "Ø«Ù…Ø§Ù†ÙŠØ©", "ØªØ³Ø¹Ø©"};
        String[] teens = {"Ø¹Ø´Ø±Ø©", "Ø£Ø­Ø¯ Ø¹Ø´Ø±", "Ø§Ø«Ù†Ø§ Ø¹Ø´Ø±", "Ø«Ù„Ø§Ø«Ø© Ø¹Ø´Ø±", "Ø£Ø±Ø¨Ø¹Ø© Ø¹Ø´Ø±", "Ø®Ù…Ø³Ø© Ø¹Ø´Ø±", "Ø³ØªØ© Ø¹Ø´Ø±", "Ø³Ø¨Ø¹Ø© Ø¹Ø´Ø±", "Ø«Ù…Ø§Ù†ÙŠØ© Ø¹Ø´Ø±", "ØªØ³Ø¹Ø© Ø¹Ø´Ø±"};
        String[] tens = {"", "", "Ø¹Ø´Ø±ÙˆÙ†", "Ø«Ù„Ø§Ø«ÙˆÙ†", "Ø£Ø±Ø¨Ø¹ÙˆÙ†", "Ø®Ù…Ø³ÙˆÙ†", "Ø³ØªÙˆÙ†", "Ø³Ø¨Ø¹ÙˆÙ†", "Ø«Ù…Ø§Ù†ÙˆÙ†", "ØªØ³Ø¹ÙˆÙ†"};
        String[] hundreds = {"", "Ù…Ø§Ø¦Ø©", "Ù…Ø¦ØªØ§Ù†", "Ø«Ù„Ø§Ø«Ù…Ø§Ø¦Ø©", "Ø£Ø±Ø¨Ø¹Ù…Ø§Ø¦Ø©", "Ø®Ù…Ø³Ù…Ø§Ø¦Ø©", "Ø³ØªÙ…Ø§Ø¦Ø©", "Ø³Ø¨Ø¹Ù…Ø§Ø¦Ø©", "Ø«Ù…Ø§Ù†Ù…Ø§Ø¦Ø©", "ØªØ³Ø¹Ù…Ø§Ø¦Ø©"};

        List<String> res = new ArrayList<>();
        int h = n / 100;
        int rem = n % 100;

        if (h > 0) res.add(hundreds[h]);

        if (rem > 0) {
            if (rem < 10) {
                res.add(ones[rem]);
            } else if (rem < 20) {
                res.add(teens[rem - 10]);
            } else {
                int t = rem / 10;
                int o = rem % 10;
                if (o > 0) res.add(ones[o] + " Ùˆ" + tens[t]);
                else res.add(tens[t]);
            }
        }
        return String.join(" Ùˆ", res);
    }

    private static String numberToWords(long n) {
        if (n == 0) return "";
        List<String> parts = new ArrayList<>();
        long billions = n / 1000000000L;
        long rem = n % 1000000000L;
        long millions = rem / 1000000L;
        rem = rem % 1000000L;
        long thousands = rem / 1000L;
        long remainder = rem % 1000L;

        if (billions > 0) {
            if (billions == 1) parts.add("Ù…Ù„ÙŠØ§Ø±");
            else if (billions == 2) parts.add("Ù…Ù„ÙŠØ§Ø±Ø§Ù†");
            else if (billions >= 3 && billions <= 10) parts.add(convertGroup((int) billions) + " Ù…Ù„ÙŠØ§Ø±Ø§Øª");
            else parts.add(convertGroup((int) billions) + " Ù…Ù„ÙŠØ§Ø±Ø§Ù‹");
        }

        if (millions > 0) {
            if (millions == 1) parts.add("Ù…Ù„ÙŠÙˆÙ†");
            else if (millions == 2) parts.add("Ù…Ù„ÙŠÙˆÙ†Ø§Ù†");
            else if (millions >= 3 && millions <= 10) parts.add(convertGroup((int) millions) + " Ù…Ù„Ø§ÙŠÙŠÙ†");
            else parts.add(convertGroup((int) millions) + " Ù…Ù„ÙŠÙˆÙ†Ø§Ù‹");
        }

        if (thousands > 0) {
            if (thousands == 1) parts.add("Ø£Ù„Ù");
            else if (thousands == 2) parts.add("Ø£Ù„ÙØ§Ù†");
            else if (thousands >= 3 && thousands <= 10) parts.add(convertGroup((int) thousands) + " Ø¢Ù„Ø§Ù");
            else parts.add(convertGroup((int) thousands) + " Ø£Ù„ÙØ§Ù‹");
        }

        if (remainder > 0) {
            parts.add(convertGroup((int) remainder));
        }

        return String.join(" Ùˆ", parts);
    }

    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
    // QR & BARCODE GENERATORS (ZXING INLINE DATA URIS)
    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•

    private static String generateQrDataUri(String text, int size) {
        try {
            QRCodeWriter qrCodeWriter = new QRCodeWriter();
            BitMatrix bitMatrix = qrCodeWriter.encode(text, BarcodeFormat.QR_CODE, size, size);
            BufferedImage img = MatrixToImageWriter.toBufferedImage(bitMatrix);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(img, "PNG", baos);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (Exception e) {
            return "";
        }
    }

    private static String generateBarcodeDataUri(String text, int width, int height) {
        try {
            Code128Writer writer = new Code128Writer();
            BitMatrix bitMatrix = writer.encode(text, BarcodeFormat.CODE_128, width, height);
            BufferedImage img = MatrixToImageWriter.toBufferedImage(bitMatrix);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(img, "PNG", baos);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (Exception e) {
            return "";
        }
    }

    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
    // CSS STYLES (MATCHING MODERN-A4 INVOICE DESIGNER SPEC)
    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•

    private static final String A4_STYLES =
            "@page { size: A4; margin: 8mm; }\n" +
            "* { box-sizing: border-box; }\n" +
            "body { font-family: 'Almarai', 'Almarai', Tahoma, Arial, sans-serif; direction: rtl; margin: 0; padding: 0; background: #f1f5f9; color: #0f172a; }\n" +
            ".modern-a4-sheet {\n" +
            "  width: 210mm;\n" +
            "  min-height: 297mm;\n" +
            "  margin: 10px auto;\n" +
            "  padding: 12mm 14mm;\n" +
            "  background: #ffffff;\n" +
            "  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.08);\n" +
            "  border-radius: 4px;\n" +
            "  position: relative;\n" +
            "}\n" +
            "@media print {\n" +
            "  body { background: #ffffff; margin: 0; }\n" +
            "  .modern-a4-sheet { margin: 0; padding: 4mm 6mm; box-shadow: none; border: none; width: 100%; min-height: auto; }\n" +
            "}\n" +
            ".modern-a4-header {\n" +
            "  display: flex;\n" +
            "  justify-content: space-between;\n" +
            "  align-items: center;\n" +
            "  margin-bottom: 10px;\n" +
            "}\n" +
            ".header-logo-box {\n" +
            "  width: 120px;\n" +
            "  display: flex;\n" +
            "  align-items: center;\n" +
            "  justify-content: center;\n" +
            "}\n" +
            ".header-center-info {\n" +
            "  flex: 1;\n" +
            "  text-align: center;\n" +
            "  padding: 0 10px;\n" +
            "}\n" +
            ".store-name-title {\n" +
            "  font-size: 22px;\n" +
            "  font-weight: 900;\n" +
            "  color: #1e3a8a;\n" +
            "  margin-bottom: 2px;\n" +
            "}\n" +
            ".store-activity-sub {\n" +
            "  font-size: 11px;\n" +
            "  color: #64748b;\n" +
            "  margin-bottom: 4px;\n" +
            "  font-weight: 600;\n" +
            "}\n" +
            ".store-tax-ids-row {\n" +
            "  display: flex;\n" +
            "  justify-content: center;\n" +
            "  gap: 12px;\n" +
            "  font-size: 11px;\n" +
            "  color: #334155;\n" +
            "  margin-bottom: 2px;\n" +
            "}\n" +
            ".store-tax-ids-row span strong {\n" +
            "  color: #0f172a;\n" +
            "  font-family: 'Almarai';\n" +
            "}\n" +
            ".store-contacts-row {\n" +
            "  display: flex;\n" +
            "  justify-content: center;\n" +
            "  gap: 15px;\n" +
            "  font-size: 11px;\n" +
            "  color: #475569;\n" +
            "  margin-top: 2px;\n" +
            "}\n" +
            ".accent-line {\n" +
            "  height: 2px;\n" +
            "  background: #1e3a8a;\n" +
            "  margin-bottom: 12px;\n" +
            "}\n" +
            ".modern-a4-title-row {\n" +
            "  display: flex;\n" +
            "  justify-content: space-between;\n" +
            "  align-items: center;\n" +
            "  margin-bottom: 12px;\n" +
            "}\n" +
            ".modern-a4-title-center-capsule {\n" +
            "  background: #1e3a8a;\n" +
            "  color: #ffffff;\n" +
            "  padding: 6px 24px;\n" +
            "  border-radius: 30px;\n" +
            "  font-weight: 800;\n" +
            "  font-size: 15px;\n" +
            "  display: inline-flex;\n" +
            "  align-items: center;\n" +
            "  gap: 8px;\n" +
            "  margin: 0 auto;\n" +
            "}\n" +
            ".modern-a4-date-left-box {\n" +
            "  font-size: 12px;\n" +
            "  color: #475569;\n" +
            "  font-weight: 700;\n" +
            "}\n" +
            ".modern-a4-customer-box {\n" +
            "  background: #f8fafc;\n" +
            "  border: 1px solid #e2e8f0;\n" +
            "  border-radius: 8px;\n" +
            "  padding: 10px 14px;\n" +
            "  margin-bottom: 12px;\n" +
            "}\n" +
            ".modern-a4-customer-header {\n" +
            "  font-size: 12px;\n" +
            "  font-weight: 800;\n" +
            "  color: #1e3a8a;\n" +
            "  margin-bottom: 6px;\n" +
            "  border-bottom: 1px dashed #cbd5e1;\n" +
            "  padding-bottom: 4px;\n" +
            "}\n" +
            ".modern-a4-customer-body {\n" +
            "  display: flex;\n" +
            "  justify-content: space-between;\n" +
            "  align-items: center;\n" +
            "  font-size: 11.5px;\n" +
            "  line-height: 1.7;\n" +
            "}\n" +
            ".modern-a4-table {\n" +
            "  width: 100%;\n" +
            "  border-collapse: collapse;\n" +
            "  margin-bottom: 12px;\n" +
            "}\n" +
            ".modern-a4-table thead tr {\n" +
            "  background: #1e3a8a;\n" +
            "  color: #ffffff;\n" +
            "}\n" +
            ".modern-a4-table th {\n" +
            "  padding: 8px 6px;\n" +
            "  font-size: 12px;\n" +
            "  font-weight: 800;\n" +
            "  border: 1px solid #1e3a8a;\n" +
            "}\n" +
            ".modern-a4-table td {\n" +
            "  padding: 7px 6px;\n" +
            "  font-size: 11.5px;\n" +
            "  border: 1px solid #e2e8f0;\n" +
            "  vertical-align: middle;\n" +
            "}\n" +
            ".modern-a4-table tr:nth-child(even) td {\n" +
            "  background: #f8fafc;\n" +
            "}\n" +
            ".modern-a4-summary-grid {\n" +
            "  display: grid;\n" +
            "  grid-template-columns: 1fr 1fr;\n" +
            "  gap: 12px;\n" +
            "  margin-bottom: 12px;\n" +
            "}\n" +
            ".modern-a4-summary-card {\n" +
            "  background: #f8fafc;\n" +
            "  border: 1px solid #e2e8f0;\n" +
            "  border-radius: 8px;\n" +
            "  padding: 8px 12px;\n" +
            "}\n" +
            ".sum-row {\n" +
            "  display: flex;\n" +
            "  justify-content: space-between;\n" +
            "  padding: 4px 0;\n" +
            "  font-size: 12px;\n" +
            "  border-bottom: 1px dashed #e2e8f0;\n" +
            "}\n" +
            ".sum-grand {\n" +
            "  background: #1e3a8a;\n" +
            "  color: #ffffff;\n" +
            "  padding: 8px 10px;\n" +
            "  border-radius: 6px;\n" +
            "  font-weight: 900;\n" +
            "  font-size: 14px;\n" +
            "  display: flex;\n" +
            "  justify-content: space-between;\n" +
            "  margin-top: 6px;\n" +
            "}\n" +
            ".modern-a4-bottom-cards {\n" +
            "  display: grid;\n" +
            "  grid-template-columns: 200px 1fr;\n" +
            "  gap: 12px;\n" +
            "  margin-bottom: 10px;\n" +
            "}\n" +
            ".modern-a4-bottom-card {\n" +
            "  background: #f8fafc;\n" +
            "  border: 1px solid #e2e8f0;\n" +
            "  border-radius: 8px;\n" +
            "  padding: 8px 12px;\n" +
            "}\n" +
            ".modern-a4-bank-line-footer {\n" +
            "  background: #f0fdf4;\n" +
            "  border: 1px solid #bbf7d0;\n" +
            "  border-radius: 6px;\n" +
            "  padding: 6px 12px;\n" +
            "  font-size: 11px;\n" +
            "  color: #166534;\n" +
            "  display: flex;\n" +
            "  align-items: center;\n" +
            "  justify-content: center;\n" +
            "  gap: 12px;\n" +
            "  margin-bottom: 12px;\n" +
            "}\n" +
            ".modern-a4-footer {\n" +
            "  display: flex;\n" +
            "  justify-content: space-between;\n" +
            "  align-items: flex-end;\n" +
            "  border-top: 1px dashed #cbd5e1;\n" +
            "  padding-top: 10px;\n" +
            "  margin-top: 8px;\n" +
            "}\n" +
            ".signature-box {\n" +
            "  width: 220px;\n" +
            "  text-align: center;\n" +
            "  font-size: 11.5px;\n" +
            "  color: #334155;\n" +
            "  font-weight: 700;\n" +
            "}\n" +
            ".stamp-space {\n" +
            "  margin-top: 30px;\n" +
            "  border-top: 1px solid #94a3b8;\n" +
            "  padding-top: 4px;\n" +
            "  color: #64748b;\n" +
            "  font-size: 10.5px;\n" +
            "}";

    private static final String RECEIPT80_STYLES =
            "@page { size: 80mm auto; margin: 2mm; }\n" +
            "body { font-family: 'Almarai','Almarai',Arial,sans-serif; direction: rtl; margin:0; padding: 4mm; color:#000; font-size: 12px; width: 72mm; }\n" +
            ".receipt { width: 72mm; }\n" +
            ".receipt-logo { max-height: 25mm; max-width: 60mm; object-fit: contain; display: block; margin: 0 auto 6px auto; }\n" +
            ".center { text-align: center; }\n" +
            ".bold { font-weight: bold; }\n" +
            ".lg { font-size: 15px; }\n" +
            ".sm { font-size: 10px; }\n" +
            ".sep { border-top: 1px dashed #000; margin: 6px 0; }\n" +
            ".sep-double { border-top: 2px solid #000; margin: 6px 0; }\n" +
            ".row { display: flex; justify-content: space-between; padding: 2px 0; font-size: 12px; }\n" +
            ".row.lg { font-size: 15px; padding: 4px 0; }\n" +
            ".item { margin-bottom: 4px; }\n" +
            ".item-name { font-weight: bold; font-size: 12px; }\n" +
            ".item-line { display: flex; justify-content: space-between; font-size: 11px; padding-right: 6px; }\n" +
            "@media print { body { margin: 0; } }";

    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
    // HELPERS
    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•

    private static String text(JsonNode n, String field, String fallback) {
        if (n == null || !n.hasNonNull(field)) return fallback;
        String v = n.get(field).asText("");
        return v.isBlank() ? fallback : v;
    }

    private static BigDecimal dec(JsonNode n, String field) {
        if (n == null || !n.hasNonNull(field)) return BigDecimal.ZERO;
        try { return new BigDecimal(n.get(field).asText()); } catch (Exception e) { return BigDecimal.ZERO; }
    }

    private static String fmt(BigDecimal v) {
        if (v == null) v = BigDecimal.ZERO;
        return v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String fmtDate(String iso) {
        if (iso == null || iso.isBlank()) return "";
        try {
            Instant i = Instant.parse(iso);
            return DATE_FMT.format(i);
        } catch (Exception e) {
            return iso;
        }
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
    // COMPATIBILITY OVERLOADS
    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
    @Deprecated
    public static void printReceipt80mm(String invoiceNumber, String customerName,
                                        java.util.List<?> items, java.math.BigDecimal subtotal,
                                        java.math.BigDecimal discount, java.math.BigDecimal delivery,
                                        java.math.BigDecimal total, java.math.BigDecimal paid,
                                        String method) {
        log.warn("Legacy printReceipt80mm called â€” use print80mm(saleId) instead. Invoice: {}", invoiceNumber);
    }

    @Deprecated
    public static void printInvoiceA4(String invoiceNumber, String customerName,
                                      java.util.List<?> items, java.math.BigDecimal subtotal,
                                      java.math.BigDecimal discount, java.math.BigDecimal delivery,
                                      java.math.BigDecimal total, java.math.BigDecimal paid,
                                      String method) {
        log.warn("Legacy printInvoiceA4 called â€” use printA4(saleId) instead. Invoice: {}", invoiceNumber);
    }
}


