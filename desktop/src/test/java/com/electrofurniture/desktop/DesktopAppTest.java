package com.electrofurniture.desktop;

import com.electrofurniture.desktop.core.auth.UserSession;
import com.electrofurniture.desktop.core.i18n.I18n;
import com.electrofurniture.desktop.core.print.InvoicePrintService;
import com.electrofurniture.desktop.model.CartItem;
import com.electrofurniture.desktop.model.ProductItem;
import javafx.application.Platform;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class DesktopAppTest {

    @BeforeAll
    static void initJavaFx() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException ignored) {
            // Toolkit already initialized
        }
    }

    @Test
    void testI18nBundles_Arabic_French_English() {
        I18n.setLocale(Locale.forLanguageTag("ar"));
        assertThat(I18n.get("app.title")).contains("إلكترو أثاث");
        assertThat(I18n.isRtl()).isTrue();

        I18n.setLocale(Locale.forLanguageTag("fr"));
        assertThat(I18n.get("app.title")).contains("ElectroMeuble Pro");
        assertThat(I18n.isRtl()).isFalse();

        I18n.setLocale(Locale.forLanguageTag("en"));
        assertThat(I18n.get("app.title")).contains("ElectroFurniture Pro");
        assertThat(I18n.isRtl()).isFalse();
    }

    @Test
    void testCartItemCalculations() {
        ProductItem product = new ProductItem();
        product.setId(UUID.randomUUID());
        product.setSku("TV-OLED-65");
        product.setNameAr("تلفاز سامسونج 65");
        product.setRetailPrice(new BigDecimal("120000.00"));
        product.setHasSerialNumber(true);

        CartItem item = new CartItem(product);
        item.setQuantity(2);
        item.setDiscount(new BigDecimal("5000.00"));
        item.setSerialNumber("SN-OLED-998877");

        // (120,000 * 2) - 5,000 = 235,000
        assertThat(item.getSubtotal()).isEqualByComparingTo(new BigDecimal("235000.00"));
        assertThat(item.getSerialNumber()).isEqualTo("SN-OLED-998877");
    }

    @Test
    void testUserSessionAuthenticationAndPermissions() {
        UserSession session = UserSession.getInstance();
        session.clear();
        assertThat(session.isAuthenticated()).isFalse();

        session.setStoreId(UUID.randomUUID());
        session.setUsername("caisse01");
        session.setFullName("Karim Cashier");
        session.setAccessToken("jwt-mock-token-xyz");
        session.setRoles(Set.of("ROLE_CASHIER"));
        session.setPermissions(Set.of("SALE_CREATE", "PRODUCT_VIEW"));

        assertThat(session.isAuthenticated()).isTrue();
        assertThat(session.hasPermission("SALE_CREATE")).isTrue();
        assertThat(session.hasPermission("SETTINGS_UPDATE")).isFalse();

        // Owner override
        session.setRoles(Set.of("ROLE_OWNER"));
        assertThat(session.hasPermission("SETTINGS_UPDATE")).isTrue();
    }

    @Test
    void testInvoicePrintService_HtmlGeneration() {
        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        com.fasterxml.jackson.databind.node.ObjectNode sale = mapper.createObjectNode();
        sale.put("invoiceNumber", "INV-202610-001");
        sale.put("saleDate", "2026-10-03T10:00:00Z");
        sale.put("sellerUsername", "admin");
        sale.put("customerName", "Ali Client");
        sale.put("saleType", "CASH");
        sale.put("paymentStatus", "PAID");
        sale.put("subtotal", 95000.0);
        sale.put("discountAmount", 0.0);
        sale.put("taxAmount", 0.0);
        sale.put("deliveryFee", 0.0);
        sale.put("grandTotal", 95000.0);
        sale.put("amountPaid", 95000.0);

        com.fasterxml.jackson.databind.node.ArrayNode items = sale.putArray("items");
        com.fasterxml.jackson.databind.node.ObjectNode item = items.addObject();
        item.put("productNameAr", "ثلاجة إل جي 500 لتر");
        item.put("productSku", "FRIDGE-LG");
        item.put("quantity", 1);
        item.put("unitPrice", 95000.0);
        item.put("totalPrice", 95000.0);

        com.fasterxml.jackson.databind.node.ObjectNode store = mapper.createObjectNode();
        store.put("name", "ElectroMeuble Store");
        store.put("phone", "0555123456");

        String receipt80Html = InvoicePrintService.build80mmHtml(sale, store);
        assertThat(receipt80Html).isNotNull();
        assertThat(receipt80Html).contains("INV-202610-001");
        assertThat(receipt80Html).contains("Ali Client");

        String invoiceA4Html = InvoicePrintService.buildA4Html(sale, store);
        assertThat(invoiceA4Html).isNotNull();
        assertThat(invoiceA4Html).contains("INV-202610-001");
        assertThat(invoiceA4Html).contains("Ali Client");
    }

    @Test
    void testLoadSettingsFxml() throws Exception {
        java.util.ResourceBundle bundle = java.util.ResourceBundle.getBundle("i18n.messages", Locale.forLanguageTag("ar"));
        javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("/fxml/settings.fxml"), bundle);
        javafx.scene.Node node = loader.load();
        assertThat(node).isNotNull();
    }

    @Test
    void testLoadPromotionsFxml() throws Exception {
        java.util.ResourceBundle bundle = java.util.ResourceBundle.getBundle("i18n.messages", Locale.forLanguageTag("ar"));
        javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("/fxml/promotions.fxml"), bundle);
        javafx.scene.Node node = loader.load();
        assertThat(node).isNotNull();
    }

    @Test
    void testLoadMainLayoutFxml() throws Exception {
        java.util.ResourceBundle bundle = java.util.ResourceBundle.getBundle("i18n.messages", Locale.forLanguageTag("ar"));
        javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("/fxml/main_layout.fxml"), bundle);
        javafx.scene.Node node = loader.load();
        assertThat(node).isNotNull();
    }
}
