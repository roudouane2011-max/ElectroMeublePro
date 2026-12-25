package com.electrofurniture.desktop.ui.reports;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public class ReportsViewController {

    private static final Logger log = LoggerFactory.getLogger(ReportsViewController.class);

    @FXML private Label lblTotalSales;
    @FXML private Label lblSalesCount;
    @FXML private Label lblGrossProfit;
    @FXML private Label lblGrossMarginPct;
    @FXML private Label lblTotalExpenses;
    @FXML private Label lblNetProfit;
    @FXML private Label lblNetMarginPct;
    @FXML private Label lblStockValuation;
    @FXML private Label lblReceivables;
    @FXML private Label lblPayables;
    @FXML private Label lblLowStockCount;
    @FXML private Label lblOverdueCount;

    @FXML private TableView<JsonNode> tableTopSelling;
    @FXML private TableColumn<JsonNode, String> colRank;
    @FXML private TableColumn<JsonNode, String> colSku;
    @FXML private TableColumn<JsonNode, String> colName;
    @FXML private TableColumn<JsonNode, String> colCategory;
    @FXML private TableColumn<JsonNode, String> colQtySold;
    @FXML private TableColumn<JsonNode, String> colRevenue;
    @FXML private TableColumn<JsonNode, String> colProfit;

    private final ObservableList<JsonNode> topSellingList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        if (colRank != null) {
            colRank.setCellValueFactory(c -> {
                int idx = tableTopSelling.getItems().indexOf(c.getValue()) + 1;
                return new SimpleStringProperty(String.valueOf(idx));
            });
        }
        if (colSku != null) {
            colSku.setCellValueFactory(c -> new SimpleStringProperty(
                    c.getValue().path("sku").asText("")));
        }
        if (colName != null) {
            colName.setCellValueFactory(c -> new SimpleStringProperty(
                    c.getValue().path("nameAr").asText(c.getValue().path("nameFr").asText("—"))));
        }
        if (colCategory != null) {
            colCategory.setCellValueFactory(c -> new SimpleStringProperty(
                    c.getValue().path("categoryName").asText("—")));
        }
        if (colQtySold != null) {
            colQtySold.setCellValueFactory(c -> new SimpleStringProperty(
                    c.getValue().path("quantitySold").asText("0")));
        }
        if (colRevenue != null) {
            colRevenue.setCellValueFactory(c -> new SimpleStringProperty(
                    fmt(dec(c.getValue(), "totalRevenue")) + " دج"));
        }
        if (colProfit != null) {
            colProfit.setCellValueFactory(c -> new SimpleStringProperty(
                    fmt(dec(c.getValue(), "totalProfit")) + " دج"));
        }

        if (tableTopSelling != null) {
            tableTopSelling.setItems(topSellingList);
        }

        loadReportData();
    }

    @FXML
    public void loadReportData() {
        // 1) Dashboard summary
        ApiClient.getInstance().getAsync("/api/v1/reports/dashboard", JsonNode.class)
                .thenAccept(node -> Platform.runLater(() -> updateDashboardUi(node)))
                .exceptionally(ex -> {
                    log.error("Dashboard load failed: {}", ex.getMessage());
                    return null;
                });

        // 2) Top selling — returns array directly
        ApiClient.getInstance().getAsync("/api/v1/reports/top-selling?limit=15", JsonNode.class)
                .thenAccept(node -> Platform.runLater(() -> {
                    topSellingList.clear();
                    if (node == null) return;
                    if (node.isArray()) {
                        List<JsonNode> items = new ArrayList<>();
                        node.forEach(items::add);
                        topSellingList.setAll(items);
                    } else if (node.has("content") && node.get("content").isArray()) {
                        List<JsonNode> items = new ArrayList<>();
                        node.get("content").forEach(items::add);
                        topSellingList.setAll(items);
                    }
                }))
                .exceptionally(ex -> {
                    log.error("Top selling load failed: {}", ex.getMessage());
                    return null;
                });
    }

    private void updateDashboardUi(JsonNode n) {
        if (n == null) return;
        String curr = "دج";

        // Sales — backend uses periodSalesTotal / todaySalesTotal
        BigDecimal salesTotal = dec(n, "periodSalesTotal");
        if (salesTotal.compareTo(BigDecimal.ZERO) == 0) {
            salesTotal = dec(n, "todaySalesTotal");
        }
        long salesCount = n.path("periodSalesCount").asLong(0);
        if (salesCount == 0) salesCount = n.path("todaySalesCount").asLong(0);

        BigDecimal grossProfit = dec(n, "grossProfit");
        BigDecimal grossPct = dec(n, "grossMarginPercentage");
        BigDecimal expenses = dec(n, "totalExpenses");
        BigDecimal netProfit = dec(n, "netProfit");
        BigDecimal netPct = dec(n, "netMarginPercentage");
        BigDecimal valuation = dec(n, "stockValuationCost");
        BigDecimal receivables = dec(n, "totalCustomerReceivables");
        BigDecimal payables = dec(n, "totalSupplierPayables");
        long lowStock = n.path("lowStockItemsCount").asLong(0);
        long overdue = n.path("overdueInstallmentsCount").asLong(0);

        if (lblTotalSales != null) lblTotalSales.setText(fmt(salesTotal) + " " + curr);
        if (lblSalesCount != null) lblSalesCount.setText(salesCount + " فاتورة");
        if (lblGrossProfit != null) lblGrossProfit.setText(fmt(grossProfit) + " " + curr);
        if (lblGrossMarginPct != null) lblGrossMarginPct.setText(fmt(grossPct) + "%");
        if (lblTotalExpenses != null) lblTotalExpenses.setText(fmt(expenses) + " " + curr);
        if (lblNetProfit != null) lblNetProfit.setText(fmt(netProfit) + " " + curr);
        if (lblNetMarginPct != null) lblNetMarginPct.setText(fmt(netPct) + "%");
        if (lblStockValuation != null) lblStockValuation.setText(fmt(valuation) + " " + curr);
        if (lblReceivables != null) lblReceivables.setText(fmt(receivables) + " " + curr);
        if (lblPayables != null) lblPayables.setText(fmt(payables) + " " + curr);
        if (lblLowStockCount != null) lblLowStockCount.setText(String.valueOf(lowStock));
        if (lblOverdueCount != null) lblOverdueCount.setText(String.valueOf(overdue));
    }

    private BigDecimal dec(JsonNode n, String field) {
        if (n == null || !n.hasNonNull(field)) return BigDecimal.ZERO;
        try { return new BigDecimal(n.get(field).asText()); } catch (Exception e) { return BigDecimal.ZERO; }
    }

    private String fmt(BigDecimal v) {
        if (v == null) v = BigDecimal.ZERO;
        return v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}