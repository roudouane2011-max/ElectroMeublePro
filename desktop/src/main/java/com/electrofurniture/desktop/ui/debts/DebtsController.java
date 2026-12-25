package com.electrofurniture.desktop.ui.debts;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.electrofurniture.desktop.core.i18n.RtlUtil;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class DebtsController {

    private static final Logger log = LoggerFactory.getLogger(DebtsController.class);

    @FXML private Label lblTotalDebt;
    @FXML private Label lblOverdue90;
    @FXML private Label lblActiveDebtors;
    @FXML private Label lblOverdueInstallments;

    @FXML private TableView<DebtorRow> tableDebts;
    @FXML private TableColumn<DebtorRow, String> colCustomer;
    @FXML private TableColumn<DebtorRow, String> colPhone;
    @FXML private TableColumn<DebtorRow, String> colTotal;
    @FXML private TableColumn<DebtorRow, String> colCurrent;
    @FXML private TableColumn<DebtorRow, String> col31to60;
    @FXML private TableColumn<DebtorRow, String> col61to90;
    @FXML private TableColumn<DebtorRow, String> col90Plus;
    @FXML private TableColumn<DebtorRow, HBox> colActions;

    private final ObservableList<DebtorRow> rows = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        setupColumns();
        tableDebts.setItems(rows);
        loadData();
    }

    private void setupColumns() {
        colCustomer.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().name));
        colPhone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().phone));
        colTotal.setCellValueFactory(c -> new SimpleStringProperty(fmt(c.getValue().total)));
        colCurrent.setCellValueFactory(c -> new SimpleStringProperty(fmt(c.getValue().current)));
        col31to60.setCellValueFactory(c -> new SimpleStringProperty(fmt(c.getValue().d31to60)));
        col61to90.setCellValueFactory(c -> new SimpleStringProperty(fmt(c.getValue().d61to90)));
        col90Plus.setCellValueFactory(c -> {
            DebtorRow r = c.getValue();
            Label lbl = new Label(fmt(r.d90Plus));
            if (r.d90Plus.compareTo(BigDecimal.ZERO) > 0) {
                lbl.setStyle("-fx-text-fill: #DC2626; -fx-font-weight: bold;");
            }
            return new SimpleStringProperty(fmt(r.d90Plus));
        });

        colActions.setCellValueFactory(c -> {
            DebtorRow r = c.getValue();
            HBox box = new HBox(6);
            box.setAlignment(Pos.CENTER);

            Button btnRemind = new Button("📱 تذكير");
            btnRemind.setStyle("-fx-background-color: #EFF6FF; -fx-text-fill: #1E6BFF; -fx-font-weight: bold; -fx-padding: 4 10; -fx-background-radius: 6; -fx-cursor: hand;");
            btnRemind.setOnAction(e -> sendReminder(r));

            Button btnPay = new Button("💰 تسديد");
            btnPay.setStyle("-fx-background-color: #ECFDF5; -fx-text-fill: #059669; -fx-font-weight: bold; -fx-padding: 4 10; -fx-background-radius: 6; -fx-cursor: hand;");
            btnPay.setOnAction(e -> quickPayment(r));

            box.getChildren().addAll(btnRemind, btnPay);
            return new SimpleObjectProperty<>(box);
        });
    }

    @FXML
    public void loadData() {
        // 1) Aging table
        ApiClient.getInstance().getAsync("/api/v1/reports/customer-aging")
                .thenAccept(node -> Platform.runLater(() -> {
                    rows.clear();
                    if (node == null) return;

                    BigDecimal total = dec(node, "totalOutstandingDebt");
                    BigDecimal d90 = dec(node, "debt90Plus");
                    int count = node.path("totalCustomersWithDebt").asInt(0);

                    if (lblTotalDebt != null) lblTotalDebt.setText(fmt(total) + " دج");
                    if (lblOverdue90 != null) lblOverdue90.setText(fmt(d90) + " دج");
                    if (lblActiveDebtors != null) lblActiveDebtors.setText(String.valueOf(count));

                    JsonNode customers = node.path("customers");
                    if (customers.isArray()) {
                        for (JsonNode c : customers) {
                            DebtorRow r = new DebtorRow();
                            r.id = c.path("customerId").asText("");
                            r.name = c.path("customerName").asText("—");
                            r.phone = c.path("phone").asText("");
                            r.total = dec(c, "totalDebt");
                            r.current = dec(c, "currentDebt");
                            r.d31to60 = dec(c, "debt31To60");
                            r.d61to90 = dec(c, "debt61To90");
                            r.d90Plus = dec(c, "debt90Plus");
                            rows.add(r);
                        }
                    }
                }))
                .exceptionally(ex -> {
                    log.error("Aging load failed: {}", ex.getMessage());
                    return null;
                });

        // 2) KPI: overdue installments count
        ApiClient.getInstance().getAsync("/api/v1/credit-contracts/dashboard-stats")
                .thenAccept(node -> Platform.runLater(() -> {
                    if (node == null) return;
                    long overdueCount = node.path("overdueCount").asLong(0);
                    if (lblOverdueInstallments != null)
                        lblOverdueInstallments.setText(String.valueOf(overdueCount));
                }))
                .exceptionally(ex -> null);
    }

    private void sendReminder(DebtorRow r) {
        if (r.phone == null || r.phone.isBlank()) {
            Alert w = new Alert(Alert.AlertType.WARNING, "لا يوجد رقم هاتف مسجل لهذا العميل", ButtonType.OK);
            ThemeManager.styleDialog(w);
            w.showAndWait();
            return;
        }
        String msg = "السلام عليكم " + r.name + "،\n" +
                "نود تذكيركم بوجود مبلغ متأخر بقيمة " + fmt(r.total) + " دج.\n" +
                "نرجو التكرم بالسداد في أقرب وقت.\n" +
                "شكرًا لتعاملكم معنا.";
        try {
            String url = "https://wa.me/" + r.phone.replaceAll("[^0-9]", "")
                    + "?text=" + URLEncoder.encode(msg, StandardCharsets.UTF_8);
            java.awt.Desktop.getDesktop().browse(java.net.URI.create(url));
        } catch (Exception e) {
            log.warn("WhatsApp open failed: {}", e.getMessage());
            // Fallback: show message
            Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
            a.setTitle("رسالة تذكير");
            ThemeManager.styleDialog(a);
            a.showAndWait();
        }
    }

    private void quickPayment(DebtorRow r) {
        TextInputDialog d = new TextInputDialog(fmt(r.total));
        d.setTitle("تسديد سريع");
        d.setHeaderText("العميل: " + r.name + "\nالرصيد: " + fmt(r.total) + " دج");
        d.setContentText("المبلغ المستلم:");
        ThemeManager.styleDialog(d);
        d.showAndWait().ifPresent(val -> {
            try {
                BigDecimal amount = new BigDecimal(val.trim());
                if (amount.compareTo(BigDecimal.ZERO) <= 0) return;
                java.util.Map<String, Object> body = java.util.Map.of(
                        "amount", amount,
                        "paymentMethod", "CASH",
                        "note", "تسديد دفعة"
                );
                ApiClient.getInstance().postAsync("/api/v1/customers/" + r.id + "/payments", body, Void.class)
                        .thenAccept(v -> Platform.runLater(this::loadData))
                        .exceptionally(ex -> {
                            Platform.runLater(() -> {
                                Alert a = new Alert(Alert.AlertType.ERROR, "فشل: " + ex.getMessage(), ButtonType.OK);
                                ThemeManager.styleDialog(a);
                                a.showAndWait();
                            });
                            return null;
                        });
            } catch (Exception e) {
                Alert err = new Alert(Alert.AlertType.ERROR, "المبلغ غير صالح", ButtonType.OK);
                ThemeManager.styleDialog(err);
                err.showAndWait();
            }
        });
    }

    private BigDecimal dec(JsonNode n, String field) {
        if (n == null || !n.hasNonNull(field)) return BigDecimal.ZERO;
        try { return new BigDecimal(n.get(field).asText()); } catch (Exception e) { return BigDecimal.ZERO; }
    }

    private String fmt(BigDecimal v) {
        if (v == null) v = BigDecimal.ZERO;
        return v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    public static class DebtorRow {
        public String id;
        public String name;
        public String phone;
        public BigDecimal total = BigDecimal.ZERO;
        public BigDecimal current = BigDecimal.ZERO;
        public BigDecimal d31to60 = BigDecimal.ZERO;
        public BigDecimal d61to90 = BigDecimal.ZERO;
        public BigDecimal d90Plus = BigDecimal.ZERO;
    }
}