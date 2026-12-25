package com.electrofurniture.desktop.ui.pos;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.electrofurniture.desktop.core.i18n.I18n;
import com.electrofurniture.desktop.core.print.InvoicePrintService;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import com.electrofurniture.desktop.model.CartItem;
import com.electrofurniture.desktop.model.CustomerItem;
import com.electrofurniture.desktop.model.WarehouseItem;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

public class CheckoutDialogController {

    private static final Logger log = LoggerFactory.getLogger(CheckoutDialogController.class);

    @FXML private Label lblCustomerName;
    @FXML private Label lblTotalAmount;
    @FXML private ComboBox<String> cbPaymentMethod;
    @FXML private VBox boxInstallment;
    @FXML private TextField txtDownPayment;
    @FXML private ComboBox<Integer> cbNumInstallments;
    @FXML private TextField txtAmountPaid;
    @FXML private Label lblBalanceType;
    @FXML private Label lblBalanceAmount;
    @FXML private TextField txtNotes;
    @FXML private Button btnConfirm;

    private WarehouseItem warehouse;
    private CustomerItem customer;
    private List<CartItem> cartItems;
    private BigDecimal deliveryFee;
    private BigDecimal grandTotal;
    private Runnable onSuccess;

    @FXML
    public void initialize() {
        cbPaymentMethod.getItems().addAll("CASH", "DEBT", "INSTALLMENT", "CARD", "BANK_TRANSFER");
        cbPaymentMethod.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(String object) {
                if (object == null) return "";
                return switch (object) {
                    case "CASH" -> "نقداً (كاش)";
                    case "DEBT" -> "آجل / على الحساب (دين)";
                    case "INSTALLMENT" -> "بيع بالتقسيط (تسهيلات)";
                    case "CARD" -> "بطاقة بنكية (CIB / الذهبية)";
                    case "BANK_TRANSFER" -> "تحويل بنكي";
                    default -> object;
                };
            }
            @Override
            public String fromString(String string) { return string; }
        });
        cbPaymentMethod.setValue("CASH");

        cbNumInstallments.getItems().addAll(3, 6, 9, 12, 18, 24);
        cbNumInstallments.setValue(12);

        cbPaymentMethod.valueProperty().addListener((obs, oldVal, newVal) -> {
            boolean isInstallment = "INSTALLMENT".equals(newVal);
            boxInstallment.setVisible(isInstallment);
            boxInstallment.setManaged(isInstallment);

            if (isInstallment || "DEBT".equals(newVal)) {
                if (customer == null || customer.getId() == null) {
                    String msg = "يرجى تحديد العميل من شاشة نقطة البيع أولاً لإجراء عملية تقسيط أو بيع بالدين";
                    Alert alert = new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK);
                    ThemeManager.styleDialog(alert);
                    alert.showAndWait();
                } else if (customer.getCreditBalance() != null && customer.getCreditBalance().compareTo(BigDecimal.ZERO) > 0) {
                    // Warning for existing debt (Section 8)
                    log.warn("Customer {} already has outstanding balance: {}", customer.getName(), customer.getCreditBalance());
                }
            }

            if (isInstallment) {
                txtAmountPaid.setText(txtDownPayment.getText());
            } else if ("DEBT".equals(newVal)) {
                txtAmountPaid.setText("0.00"); // allows partial or zero down payment for debt
            } else {
                txtAmountPaid.setText(grandTotal != null ? grandTotal.setScale(2, RoundingMode.HALF_UP).toPlainString() : "0.00");
            }
            updateBalance();
        });

        txtDownPayment.textProperty().addListener((obs, o, n) -> {
            if ("INSTALLMENT".equals(cbPaymentMethod.getValue())) {
                txtAmountPaid.setText(n);
                updateBalance();
            }
        });

        txtAmountPaid.textProperty().addListener((obs, o, n) -> updateBalance());
    }

    public void initData(WarehouseItem warehouse, CustomerItem customer,
                         List<CartItem> cartItems, BigDecimal subtotal,
                         BigDecimal discount, BigDecimal deliveryFee,
                         BigDecimal grandTotal, Runnable onSuccess) {
        this.warehouse = warehouse;
        this.customer = customer;
        this.cartItems = new ArrayList<>(cartItems);
        this.deliveryFee = deliveryFee;
        this.grandTotal = grandTotal;
        this.onSuccess = onSuccess;

        String custName = (customer != null && customer.getId() != null) ? customer.getName() : I18n.get("pos.walkInCustomer");
        lblCustomerName.setText(I18n.get("invoice.customer") + " " + custName);
        lblTotalAmount.setText(grandTotal.setScale(2, RoundingMode.HALF_UP) + " " + I18n.get("common.currency"));

        txtAmountPaid.setText(grandTotal.setScale(2, RoundingMode.HALF_UP).toPlainString());
        updateBalance();
    }

    private void updateBalance() {
        if (grandTotal == null) return;
        BigDecimal paid = parseBigDecimal(txtAmountPaid.getText());
        BigDecimal diff = paid.subtract(grandTotal);

        if (diff.compareTo(BigDecimal.ZERO) >= 0) {
            lblBalanceType.setText(I18n.get("checkout.balance.return"));
            lblBalanceAmount.setText(diff.setScale(2, RoundingMode.HALF_UP) + " " + I18n.get("common.currency"));
            lblBalanceAmount.setStyle("-fx-text-fill: -color-success;");
        } else {
            lblBalanceType.setText(I18n.get("checkout.amountRemaining"));
            lblBalanceAmount.setText(diff.abs().setScale(2, RoundingMode.HALF_UP) + " " + I18n.get("common.currency"));
            lblBalanceAmount.setStyle("-fx-text-fill: -color-danger;");
        }
    }

    @FXML
    private void handleConfirm() {
        btnConfirm.setDisable(true);

        Map<String, Object> payload = new HashMap<>();
        if (customer != null && customer.getId() != null) {
            payload.put("customerId", customer.getId().toString());
        }
        payload.put("warehouseId", warehouse.getId().toString());
        payload.put("deliveryFee", deliveryFee);
        payload.put("notes", txtNotes.getText());
        payload.put("idempotencyKey", UUID.randomUUID().toString());

        // Items
        List<Map<String, Object>> itemsList = new ArrayList<>();
        for (CartItem ci : cartItems) {
            Map<String, Object> itemMap = new HashMap<>();
            itemMap.put("productId", ci.getProductId().toString());
            itemMap.put("quantity", ci.getQuantity());
            itemMap.put("unitPrice", ci.getUnitPrice());
            itemMap.put("discountAmount", ci.getDiscount());
            if (ci.getSerialNumber() != null && !ci.getSerialNumber().isBlank()) {
                itemMap.put("serialNumber", ci.getSerialNumber());
            }
            itemsList.add(itemMap);
        }
        payload.put("items", itemsList);

        // Payments
        String method = cbPaymentMethod.getValue();
        BigDecimal paid = parseBigDecimal(txtAmountPaid.getText());

        if ("INSTALLMENT".equals(method)) {
            Map<String, Object> plan = new HashMap<>();
            plan.put("downPayment", parseBigDecimal(txtDownPayment.getText()));
            plan.put("numInstallments", cbNumInstallments.getValue());
            payload.put("installmentPlan", plan);
        } else {
            List<Map<String, Object>> paymentsList = new ArrayList<>();
            Map<String, Object> pMap = new HashMap<>();
            pMap.put("paymentMethod", method);
            pMap.put("amount", paid.min(grandTotal));
            paymentsList.add(pMap);
            payload.put("payments", paymentsList);
        }

        ApiClient.getInstance().postAsync("/api/v1/sales", payload, JsonNode.class)
                .thenAccept(res -> Platform.runLater(() -> onSaleCompleted(res, paid, method)))
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        btnConfirm.setDisable(false);
                        log.error("Failed to confirm sale: {}", ex.getMessage());
                        String msg = "فشل تسجيل الفاتورة: ";
                        Alert alert = new Alert(Alert.AlertType.ERROR, msg + (ex != null ? ex.getMessage() : ""), ButtonType.OK);
                        ThemeManager.styleDialog(alert);
                        alert.showAndWait();
                    });
                    return null;
                });
    }

    private void onSaleCompleted(JsonNode res, BigDecimal paid, String method) {
        String invoiceNumber = res != null && res.has("invoiceNumber") ? res.get("invoiceNumber").asText() : "INV-NEW";

        // Prompt Print Choice
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(I18n.get("checkout.success.title"));
        alert.setHeaderText(I18n.get("checkout.success.header", invoiceNumber));
        alert.setContentText(I18n.get("checkout.success.print"));

        ButtonType btnThermal = new ButtonType(I18n.get("invoice.printThermal"));
        ButtonType btnA4 = new ButtonType(I18n.get("invoice.printA4"));
        ButtonType btnNo = new ButtonType("إغلاق بدون طباعة", ButtonBar.ButtonData.CANCEL_CLOSE);

        alert.getButtonTypes().setAll(btnThermal, btnA4, btnNo);
        ThemeManager.styleDialog(alert);

        Optional<ButtonType> printChoice = alert.showAndWait();
        if (printChoice.isPresent()) {
            String saleId = (res != null && res.hasNonNull("id")) ? res.get("id").asText() : null;
            if (saleId != null && !saleId.isBlank()) {
                if (printChoice.get() == btnThermal) {
                    InvoicePrintService.print80mm(saleId);
                } else if (printChoice.get() == btnA4) {
                    InvoicePrintService.printA4(saleId);
                }
            } else {
                log.warn("Cannot print: no sale ID in response");
            }
        }

        if (onSuccess != null) {
            onSuccess.run();
        }

        Stage stage = (Stage) btnConfirm.getScene().getWindow();
        stage.close();
    }

    @FXML
    private void handleCancel() {
        Stage stage = (Stage) btnConfirm.getScene().getWindow();
        stage.close();
    }

    private BigDecimal parseBigDecimal(String str) {
        if (str == null || str.isBlank()) return BigDecimal.ZERO;
        try {
            return new BigDecimal(str.trim());
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }
}
