package com.electrofurniture.desktop.ui.purchases;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.electrofurniture.desktop.core.i18n.RtlUtil;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class PurchasesController {

    private static final Logger log = LoggerFactory.getLogger(PurchasesController.class);
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.systemDefault());

    @FXML private TextField txtSearch;
    @FXML private Button btnFilterAll;
    @FXML private Button btnFilterPaid;
    @FXML private Button btnFilterPartial;
    @FXML private Button btnFilterUnpaid;

    @FXML private VBox purchasesTableContainer;
    @FXML private Label lblSummary;

    private final ObservableList<PurchaseRow> purchases = FXCollections.observableArrayList();
    private String currentFilter = null;
    private String currentSearch = "";

    @FXML
    public void initialize() {
        loadPurchases();
    }

    @FXML
    public void loadPurchases() {
        ApiClient.getInstance().getAsync("/api/v1/purchases?size=200&sort=invoiceDate,desc")
                .thenAccept(node -> Platform.runLater(() -> {
                    purchases.clear();
                    if (node == null || !node.has("content")) { render(); return; }

                    for (JsonNode p : node.get("content")) {
                        PurchaseRow r = new PurchaseRow();
                        r.id = p.path("id").asText("");
                        r.invoiceNumber = p.path("invoiceNumber").asText("—");
                        r.supplier = p.path("supplierName").asText("مورد");
                        r.status = p.path("status").asText("DRAFT");
                        r.total = dec(p, "grandTotal");
                        r.paid = dec(p, "amountPaid");
                        r.remaining = dec(p, "amountRemaining");
                        if (p.hasNonNull("invoiceDate")) {
                            try { r.invoiceDate = Instant.parse(p.get("invoiceDate").asText() + "T00:00:00Z"); }
                            catch (Exception ignored) {}
                        }
                        purchases.add(r);
                    }
                    applyFilter();
                }))
                .exceptionally(ex -> {
                    log.error("Load purchases failed: {}", ex.getMessage());
                    return null;
                });
    }

    private void applyFilter() {
        String search = currentSearch != null ? currentSearch.trim().toLowerCase() : "";
        List<PurchaseRow> filtered = new ArrayList<>();
        for (PurchaseRow p : purchases) {
            if (currentFilter != null && !currentFilter.equals(p.status)) continue;
            if (!search.isEmpty()) {
                boolean m = p.invoiceNumber.toLowerCase().contains(search)
                        || p.supplier.toLowerCase().contains(search);
                if (!m) continue;
            }
            filtered.add(p);
        }
        renderList(filtered);
    }

    @FXML public void filterAll()      { currentFilter = null;         setActive(btnFilterAll);     applyFilter(); }
    @FXML public void filterPaid()     { currentFilter = "PAID";       setActive(btnFilterPaid);    applyFilter(); }
    @FXML public void filterPartial()  { currentFilter = "PARTIALLY_PAID"; setActive(btnFilterPartial); applyFilter(); }
    @FXML public void filterUnpaid()   { currentFilter = "CONFIRMED";  setActive(btnFilterUnpaid);  applyFilter(); }

    @FXML
    public void handleSearch() {
        currentSearch = txtSearch != null ? txtSearch.getText() : "";
        applyFilter();
    }

    private void setActive(Button active) {
        Button[] all = {btnFilterAll, btnFilterPaid, btnFilterPartial, btnFilterUnpaid};
        for (Button b : all) if (b != null) b.getStyleClass().remove("filter-chip-active");
        if (active != null && !active.getStyleClass().contains("filter-chip-active"))
            active.getStyleClass().add("filter-chip-active");
    }

    private void render() { renderList(new ArrayList<>(purchases)); }

    private void renderList(List<PurchaseRow> list) {
        if (purchasesTableContainer == null) return;
        purchasesTableContainer.getChildren().clear();

        BigDecimal total = list.stream().map(r -> r.total).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (lblSummary != null)
            lblSummary.setText("عرض " + list.size() + " فاتورة • الإجمالي: " + fmt(total) + " دج");

        if (list.isEmpty()) {
            VBox empty = new VBox(8);
            empty.setAlignment(Pos.CENTER);
            empty.setStyle("-fx-padding: 60;");
            Label ico = new Label("📦");
            ico.setStyle("-fx-font-size: 48px; -fx-opacity: 0.3;");
            Label msg = new Label("لا توجد فواتير مشتريات");
            msg.setStyle("-fx-text-fill: #64748B; -fx-font-size: 14px;");
            empty.getChildren().addAll(ico, msg);
            purchasesTableContainer.getChildren().add(empty);
            return;
        }

        for (PurchaseRow r : list) {
            purchasesTableContainer.getChildren().add(createRow(r));
        }
    }

    private HBox createRow(PurchaseRow r) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_RIGHT);
        row.setStyle("-fx-padding: 10 12; -fx-border-color: #F1F5F9; -fx-border-width: 0 0 1 0; -fx-background-color: white;");

        HBox actions = new HBox(6);
        actions.setAlignment(Pos.CENTER);
        actions.setPrefWidth(100);
        Button btnView = new Button("👁");
        btnView.setStyle("-fx-background-color: #EFF6FF; -fx-text-fill: #1E6BFF; -fx-padding: 4 10; -fx-background-radius: 6; -fx-cursor: hand;");
        actions.getChildren().add(btnView);

        Label lblDate = new Label(r.invoiceDate != null ? DATE_FMT.format(r.invoiceDate) : "—");
        lblDate.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B;");
        lblDate.setPrefWidth(110);
        lblDate.setAlignment(Pos.CENTER_RIGHT);

        Label badge = new Label();
        badge.getStyleClass().add("badge-pill");
        switch (r.status) {
            case "PAID" -> { badge.setText("مدفوع"); badge.setStyle("-fx-background-color: #DCFCE7; -fx-text-fill: #059669; -fx-font-weight: bold; -fx-padding: 4 12; -fx-background-radius: 6;"); }
            case "PARTIALLY_PAID" -> { badge.setText("جزئي"); badge.setStyle("-fx-background-color: #E0F2FE; -fx-text-fill: #0284C7; -fx-font-weight: bold; -fx-padding: 4 12; -fx-background-radius: 6;"); }
            case "VOID" -> { badge.setText("ملغاة"); badge.setStyle("-fx-background-color: #F1F5F9; -fx-text-fill: #64748B; -fx-font-weight: bold; -fx-padding: 4 12; -fx-background-radius: 6;"); }
            default -> { badge.setText("غير مدفوع"); badge.setStyle("-fx-background-color: #FEE2E2; -fx-text-fill: #DC2626; -fx-font-weight: bold; -fx-padding: 4 12; -fx-background-radius: 6;"); }
        }
        HBox statusBox = new HBox(badge);
        statusBox.setPrefWidth(100);
        statusBox.setAlignment(Pos.CENTER);

        Label lblTotal = new Label(fmt(r.total) + " دج");
        lblTotal.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #1E293B;");
        lblTotal.setPrefWidth(130);
        lblTotal.setAlignment(Pos.CENTER_RIGHT);

        Label lblRemaining = new Label(
                r.remaining.compareTo(BigDecimal.ZERO) > 0 ? "متبقي: " + fmt(r.remaining) : "—");
        lblRemaining.setStyle(r.remaining.compareTo(BigDecimal.ZERO) > 0
                ? "-fx-text-fill: #DC2626; -fx-font-size: 11px;"
                : "-fx-text-fill: #94A3B8; -fx-font-size: 11px;");
        lblRemaining.setPrefWidth(120);
        lblRemaining.setAlignment(Pos.CENTER_RIGHT);

        Label lblSupplier = new Label(r.supplier);
        lblSupplier.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #1E293B;");
        lblSupplier.setPrefWidth(180);
        lblSupplier.setAlignment(Pos.CENTER_RIGHT);

        Label lblInvoice = new Label(r.invoiceNumber);
        lblInvoice.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B;");
        lblInvoice.setPrefWidth(150);
        lblInvoice.setAlignment(Pos.CENTER_RIGHT);

        row.getChildren().addAll(actions, lblDate, statusBox, lblTotal, lblRemaining, lblSupplier, lblInvoice);
        return row;
    }

    private BigDecimal dec(JsonNode n, String f) {
        if (n == null || !n.hasNonNull(f)) return BigDecimal.ZERO;
        try { return new BigDecimal(n.get(f).asText()); } catch (Exception e) { return BigDecimal.ZERO; }
    }
    private String fmt(BigDecimal v) {
        if (v == null) v = BigDecimal.ZERO;
        return v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    public static class PurchaseRow {
        public String id;
        public String invoiceNumber;
        public String supplier;
        public String status;
        public BigDecimal total = BigDecimal.ZERO;
        public BigDecimal paid = BigDecimal.ZERO;
        public BigDecimal remaining = BigDecimal.ZERO;
        public Instant invoiceDate;
    }
}