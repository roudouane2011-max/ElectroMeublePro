package com.electrofurniture.desktop.ui.orders;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.electrofurniture.desktop.core.i18n.RtlUtil;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class OrdersController {

    private static final Logger log = LoggerFactory.getLogger(OrdersController.class);
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

    @FXML private TextField txtSearch;
    @FXML private Button btnFilterAll;
    @FXML private Button btnFilterPaid;
    @FXML private Button btnFilterCredit;
    @FXML private Button btnFilterInstallment;
    @FXML private Button btnExportCsv;

    @FXML private VBox ordersTableContainer;
    @FXML private Label lblSummary;

    private final ObservableList<SaleRow> sales = FXCollections.observableArrayList();
    private FilteredList<SaleRow> filtered;
    private String currentFilter = null;
    private String currentSearch = "";

    @FXML
    public void initialize() {
        if (filtered == null) filtered = new FilteredList<>(sales, s -> true);
        loadSales();
    }

    // ══════════════════════════════════════════════════════════════
    // Load sales from Backend
    // ══════════════════════════════════════════════════════════════
    @FXML
    public void loadSales() {
        ApiClient.getInstance().getAsync("/api/v1/sales?size=200&sort=saleDate,desc")
                .thenAccept(node -> Platform.runLater(() -> {
                    sales.clear();
                    if (node == null || !node.has("content")) {
                        renderTable();
                        return;
                    }
                    JsonNode content = node.get("content");
                    if (content.isArray()) {
                        for (JsonNode s : content) {
                            SaleRow r = new SaleRow();
                            r.id = s.path("id").asText("");
                            r.invoiceNumber = s.path("invoiceNumber").asText("—");
                            r.customer = s.path("customerName").asText("زبون عابر");
                            r.seller = s.path("sellerUsername").asText("");
                            r.saleType = s.path("saleType").asText("CASH");
                            r.paymentStatus = s.path("paymentStatus").asText("PAID");
                            r.status = s.path("status").asText("CONFIRMED");
                            r.total = decimal(s, "grandTotal");
                            r.paid = decimal(s, "amountPaid");
                            r.remaining = decimal(s, "amountRemaining");
                            r.itemCount = s.has("items") && s.get("items").isArray()
                                    ? s.get("items").size() : 0;
                            if (s.hasNonNull("saleDate")) {
                                try { r.saleDate = Instant.parse(s.get("saleDate").asText()); }
                                catch (Exception ignored) {}
                            }
                            sales.add(r);
                        }
                    }
                    applyFilters();
                }))
                .exceptionally(ex -> {
                    log.error("Load sales failed: {}", ex.getMessage());
                    return null;
                });
    }

    private void applyFilters() {
        String search = currentSearch != null ? currentSearch.trim().toLowerCase() : "";
        filtered.setPredicate(s -> {
            // Type filter
            if (currentFilter != null) {
                switch (currentFilter) {
                    case "PAID":
                        if (!"PAID".equals(s.paymentStatus) || !"CASH".equals(s.saleType)) return false;
                        break;
                    case "CREDIT":
                        if (!"CREDIT".equals(s.saleType)) return false;
                        break;
                    case "INSTALLMENT":
                        if (!"INSTALLMENT".equals(s.saleType)) return false;
                        break;
                }
            }
            // Search
            if (search.isEmpty()) return true;
            return (s.invoiceNumber != null && s.invoiceNumber.toLowerCase().contains(search))
                    || (s.customer != null && s.customer.toLowerCase().contains(search));
        });
        renderTable();
    }

    @FXML public void filterAll()          { currentFilter = null;          setActive(btnFilterAll);         applyFilters(); }
    @FXML public void filterPaid()         { currentFilter = "PAID";        setActive(btnFilterPaid);        applyFilters(); }
    @FXML public void filterCredit()       { currentFilter = "CREDIT";      setActive(btnFilterCredit);      applyFilters(); }
    @FXML public void filterInstallment()  { currentFilter = "INSTALLMENT"; setActive(btnFilterInstallment); applyFilters(); }

    private void setActive(Button active) {
        Button[] all = {btnFilterAll, btnFilterPaid, btnFilterCredit, btnFilterInstallment};
        for (Button b : all) if (b != null) b.getStyleClass().remove("filter-chip-active");
        if (active != null && !active.getStyleClass().contains("filter-chip-active"))
            active.getStyleClass().add("filter-chip-active");
    }

    // ══════════════════════════════════════════════════════════════
    // Render rows dynamically
    // ══════════════════════════════════════════════════════════════
    private void renderTable() {
        if (ordersTableContainer == null) return;
        ordersTableContainer.getChildren().clear();

        List<SaleRow> list = new ArrayList<>(filtered);

        // Summary
        if (lblSummary != null) {
            BigDecimal totalSum = list.stream()
                    .map(r -> r.total != null ? r.total : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            lblSummary.setText("عرض " + list.size() + " فاتورة • الإجمالي: "
                    + fmt(totalSum) + " دج");
        }

        if (list.isEmpty()) {
            Label empty = new Label("لا توجد فواتير مطابقة");
            empty.setStyle("-fx-text-fill: #94A3B8; -fx-padding: 40; -fx-font-size: 14px;");
            ordersTableContainer.getChildren().add(empty);
            return;
        }

        for (SaleRow r : list) {
            ordersTableContainer.getChildren().add(createRow(r));
        }
    }

    private HBox createRow(SaleRow r) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_RIGHT);
        row.setStyle("-fx-padding: 10 12; -fx-border-color: #F1F5F9; -fx-border-width: 0 0 1 0; -fx-background-color: white;");
        row.setOnMouseEntered(e -> row.setStyle(row.getStyle() + "-fx-background-color: #F8FAFC;"));
        row.setOnMouseExited(e -> row.setStyle("-fx-padding: 10 12; -fx-border-color: #F1F5F9; -fx-border-width: 0 0 1 0; -fx-background-color: white;"));

        // Actions
        HBox actions = new HBox(6);
        actions.setAlignment(Pos.CENTER);
        actions.setPrefWidth(100);

        Button btnView = new Button("👁");
        btnView.setStyle("-fx-background-color: #EFF6FF; -fx-text-fill: #1E6BFF; -fx-padding: 4 10; -fx-background-radius: 6; -fx-cursor: hand;");
        btnView.setTooltip(new Tooltip("عرض التفاصيل"));
        btnView.setOnAction(e -> showSaleDetails(r));

        Button btnPrint = new Button("🖨");
        btnPrint.setStyle("-fx-background-color: #E0F2FE; -fx-text-fill: #0284C7; -fx-padding: 4 10; -fx-background-radius: 6; -fx-cursor: hand;");
        btnPrint.setTooltip(new Tooltip("طباعة الفاتورة"));
        btnPrint.setOnAction(e -> showPrintMenu(r, btnPrint));

        actions.getChildren().addAll(btnView, btnPrint);

        // Date
        VBox dateBox = new VBox(2);
        dateBox.setPrefWidth(130);
        dateBox.setAlignment(Pos.CENTER_RIGHT);
        Label d = new Label(r.saleDate != null ? DATE_FMT.format(r.saleDate) : "—");
        d.setStyle("-fx-font-size: 12px; -fx-text-fill: #1E293B;");
        dateBox.getChildren().add(d);

        // Status badge
        Label badge = new Label();
        badge.getStyleClass().add("badge-pill");
        styleStatusBadge(badge, r);
        HBox statusBox = new HBox(badge);
        statusBox.setAlignment(Pos.CENTER);
        statusBox.setPrefWidth(100);

        // Total
        Label lblTotal = new Label(fmt(r.total) + " دج");
        lblTotal.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #1E293B;");
        lblTotal.setPrefWidth(120);
        lblTotal.setAlignment(Pos.CENTER_RIGHT);

        // Remaining
        Label lblRemaining = new Label(r.remaining != null && r.remaining.compareTo(BigDecimal.ZERO) > 0
                ? "متبقي: " + fmt(r.remaining)
                : "—");
        lblRemaining.setStyle(r.remaining != null && r.remaining.compareTo(BigDecimal.ZERO) > 0
                ? "-fx-text-fill: #DC2626; -fx-font-size: 11px;"
                : "-fx-text-fill: #94A3B8; -fx-font-size: 11px;");
        lblRemaining.setPrefWidth(120);
        lblRemaining.setAlignment(Pos.CENTER_RIGHT);

        // Items count
        Label lblItems = new Label(r.itemCount + " منتج");
        lblItems.setStyle("-fx-text-fill: #64748B; -fx-font-size: 12px;");
        lblItems.setPrefWidth(90);
        lblItems.setAlignment(Pos.CENTER_RIGHT);

        // Customer
        Label lblCustomer = new Label(r.customer);
        lblCustomer.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #1E293B;");
        lblCustomer.setPrefWidth(150);
        lblCustomer.setAlignment(Pos.CENTER_RIGHT);

        // Invoice #
        Label lblInvoice = new Label(r.invoiceNumber);
        lblInvoice.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B;");
        lblInvoice.setPrefWidth(150);
        lblInvoice.setAlignment(Pos.CENTER_RIGHT);

        row.getChildren().addAll(actions, dateBox, statusBox, lblTotal, lblRemaining, lblItems, lblCustomer, lblInvoice);
        return row;
    }

    private void styleStatusBadge(Label badge, SaleRow r) {
        if ("VOID".equals(r.status)) {
            badge.setText("ملغاة");
            badge.setStyle("-fx-background-color: #F1F5F9; -fx-text-fill: #64748B; -fx-font-weight: bold; -fx-padding: 4 12; -fx-background-radius: 6;");
            return;
        }
        switch (r.saleType) {
            case "INSTALLMENT" -> {
                badge.setText("💳 تقسيط");
                badge.setStyle("-fx-background-color: #EFF6FF; -fx-text-fill: #1E6BFF; -fx-font-weight: bold; -fx-padding: 4 12; -fx-background-radius: 6;");
            }
            case "CREDIT" -> {
                badge.setText("🔹 دين");
                badge.setStyle("-fx-background-color: #E0F2FE; -fx-text-fill: #0284C7; -fx-font-weight: bold; -fx-padding: 4 12; -fx-background-radius: 6;");
            }
            default -> {
                if ("PAID".equals(r.paymentStatus)) {
                    badge.setText("✅ مدفوع");
                    badge.setStyle("-fx-background-color: #DCFCE7; -fx-text-fill: #059669; -fx-font-weight: bold; -fx-padding: 4 12; -fx-background-radius: 6;");
                } else if ("PARTIAL".equals(r.paymentStatus)) {
                    badge.setText("جزئي");
                    badge.setStyle("-fx-background-color: #E0F2FE; -fx-text-fill: #0284C7; -fx-font-weight: bold; -fx-padding: 4 12; -fx-background-radius: 6;");
                } else {
                    badge.setText("غير مدفوع");
                    badge.setStyle("-fx-background-color: #FEE2E2; -fx-text-fill: #DC2626; -fx-font-weight: bold; -fx-padding: 4 12; -fx-background-radius: 6;");
                }
            }
        }
    }

    // ══════════════════════════════════════════════════════════════
    // Show sale details dialog
    // ══════════════════════════════════════════════════════════════
    @SuppressWarnings("unchecked")
    private void showSaleDetails(SaleRow r) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("تفاصيل الفاتورة " + r.invoiceNumber);
        dialog.setHeaderText(null);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        VBox content = new VBox(12);
        content.setStyle("-fx-padding: 16;");
        content.setPrefWidth(560);

        // Header
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_RIGHT);
        Label title = new Label(r.invoiceNumber);
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #1E6BFF;");
        header.getChildren().add(title);
        content.getChildren().add(header);

        // Info grid
        content.getChildren().add(infoRow("العميل", r.customer));
        content.getChildren().add(infoRow("التاريخ", r.saleDate != null ? DATE_FMT.format(r.saleDate) : "—"));
        content.getChildren().add(infoRow("النوع", saleTypeLabel(r.saleType)));
        content.getChildren().add(infoRow("الحالة", paymentStatusLabel(r.paymentStatus)));
        content.getChildren().add(new Separator());
        content.getChildren().add(infoRow("الإجمالي", fmt(r.total) + " دج"));
        content.getChildren().add(infoRow("المدفوع", fmt(r.paid) + " دج"));
        content.getChildren().add(infoRow("المتبقي", fmt(r.remaining) + " دج"));
        content.getChildren().add(new Separator());
        content.getChildren().add(infoRow("عدد المنتجات", r.itemCount + ""));

        // Load items
        ApiClient.getInstance().getAsync("/api/v1/sales/" + r.id)
                .thenAccept(node -> Platform.runLater(() -> {
                    if (node != null && node.has("items") && node.get("items").isArray()) {
                        TableView<Map<String, String>> itemsTable = new TableView<>();
                        TableColumn<Map<String, String>, String> cQty = new TableColumn<>("الكمية");
                        cQty.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().get("qty")));
                        TableColumn<Map<String, String>, String> cPrice = new TableColumn<>("السعر");
                        cPrice.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().get("price")));
                        TableColumn<Map<String, String>, String> cTotal = new TableColumn<>("الإجمالي");
                        cTotal.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().get("total")));
                        TableColumn<Map<String, String>, String> cName = new TableColumn<>("المنتج");
                        cName.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().get("name")));
                        itemsTable.getColumns().addAll(cQty, cPrice, cTotal, cName);
                        itemsTable.setPrefHeight(200);

                        ObservableList<Map<String, String>> rows = FXCollections.observableArrayList();
                        for (JsonNode it : node.get("items")) {
                            Map<String, String> m = new HashMap<>();
                            m.put("qty", it.path("quantity").asText("0"));
                            m.put("price", it.path("unitPrice").asText("0"));
                            m.put("total", it.path("lineTotal").asText("0"));
                            m.put("name", it.path("productNameAr").asText("—"));
                            rows.add(m);
                        }
                        itemsTable.setItems(rows);
                        content.getChildren().add(itemsTable);
                    }
                }));

        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.setPrefHeight(480);
        dialog.getDialogPane().setContent(sp);
        ThemeManager.styleDialog(dialog);
        dialog.showAndWait();
    }

    private HBox infoRow(String label, String value) {
        HBox h = new HBox(10);
        h.setAlignment(Pos.CENTER_RIGHT);
        Label l = new Label(label + ":");
        l.setStyle("-fx-text-fill: #64748B; -fx-font-size: 12px;");
        l.setPrefWidth(140);
        Label v = new Label(value);
        v.setStyle("-fx-font-weight: bold; -fx-text-fill: #1E293B; -fx-font-size: 13px;");
        h.getChildren().addAll(l, v);
        return h;
    }

    private String saleTypeLabel(String t) {
        return switch (t) {
            case "INSTALLMENT" -> "💳 تقسيط";
            case "CREDIT" -> "🔹 دين";
            default -> "✅ نقدي";
        };
    }

    private String paymentStatusLabel(String p) {
        return switch (p) {
            case "PAID" -> "مدفوع";
            case "PARTIAL" -> "جزئي";
            case "UNPAID" -> "غير مدفوع";
            case "INSTALLMENT" -> "تقسيط";
            default -> p;
        };
    }

    // ══════════════════════════════════════════════════════════════
    // CSV Export
    // ══════════════════════════════════════════════════════════════
    @FXML
    public void exportCsv() {
        FileChooser fc = new FileChooser();
        fc.setTitle("حفظ ملف CSV");
        fc.setInitialFileName("sales_export_" + System.currentTimeMillis() + ".csv");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
        File file = fc.showSaveDialog(null);

        if (file == null) return;

        try (FileWriter w = new FileWriter(file)) {
            // BOM for Excel UTF-8
            w.write('\ufeff');
            w.write("رقم الفاتورة,التاريخ,العميل,النوع,الحالة,الإجمالي,المدفوع,المتبقي\n");
            for (SaleRow r : filtered) {
                w.write(String.format("%s,%s,%s,%s,%s,%s,%s,%s%n",
                        esc(r.invoiceNumber),
                        r.saleDate != null ? DATE_FMT.format(r.saleDate) : "",
                        esc(r.customer),
                        r.saleType,
                        r.paymentStatus,
                        fmt(r.total), fmt(r.paid), fmt(r.remaining)));
            }
            Alert ok = new Alert(Alert.AlertType.INFORMATION,
                    "✅ تم تصدير " + filtered.size() + " سجل إلى:\n" + file.getAbsolutePath(), ButtonType.OK);
            ThemeManager.styleDialog(ok);
            ok.showAndWait();
        } catch (Exception e) {
            log.error("CSV export failed: {}", e.getMessage());
            Alert err = new Alert(Alert.AlertType.ERROR, "فشل التصدير: " + e.getMessage(), ButtonType.OK);
            ThemeManager.styleDialog(err);
            err.showAndWait();
        }
    }

    private String esc(String s) {
        if (s == null) return "";
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    // ══════════════════════════════════════════════════════════════
    // Search hook — يتصل من FXML
    // ══════════════════════════════════════════════════════════════
    public void setSearch(String s) {
        this.currentSearch = s;
        applyFilters();
    }

    @FXML
    public void handleSearch() {
        if (txtSearch != null) setSearch(txtSearch.getText());
    }

    // ══════════════════════════════════════════════════════════════
    private BigDecimal decimal(JsonNode n, String field) {
        if (n == null || !n.hasNonNull(field)) return BigDecimal.ZERO;
        try { return new BigDecimal(n.get(field).asText()); } catch (Exception e) { return BigDecimal.ZERO; }
    }

    private String fmt(BigDecimal v) {
        if (v == null) v = BigDecimal.ZERO;
        return v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    public static class SaleRow {
        public String id;
        public String invoiceNumber;
        public String customer;
        public String seller;
        public String saleType;
        public String paymentStatus;
        public String status;
        public BigDecimal total = BigDecimal.ZERO;
        public BigDecimal paid = BigDecimal.ZERO;
        public BigDecimal remaining = BigDecimal.ZERO;
        public int itemCount;
        public Instant saleDate;
    }

    // ══════════════════════════════════════════════════════════════
    // Print menu (A4 / 80mm)
    // ══════════════════════════════════════════════════════════════
    private void showPrintMenu(SaleRow r, Button anchor) {
        javafx.scene.control.ContextMenu menu = new javafx.scene.control.ContextMenu();

        javafx.scene.control.MenuItem a4 = new javafx.scene.control.MenuItem("🖨  طباعة A4");
        a4.setOnAction(e -> com.electrofurniture.desktop.core.print.InvoicePrintService.printA4(r.id));

        javafx.scene.control.MenuItem thermal = new javafx.scene.control.MenuItem("📄  طباعة 80mm (حراري)");
        thermal.setOnAction(e -> com.electrofurniture.desktop.core.print.InvoicePrintService.print80mm(r.id));

        menu.getItems().addAll(a4, thermal);
        menu.show(anchor, javafx.geometry.Side.BOTTOM, 0, 0);
    }
}