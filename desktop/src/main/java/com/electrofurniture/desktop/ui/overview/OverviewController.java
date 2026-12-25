package com.electrofurniture.desktop.ui.overview;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class OverviewController {

    private static final Logger log = LoggerFactory.getLogger(OverviewController.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("ar"));

    @FXML private Label lblTodaySales;
    @FXML private Label lblNewOrders;
    @FXML private Label lblLowStock;
    @FXML private Label lblDelayedOrders;

    @FXML private AreaChart<String, Number> salesChart;
    @FXML private CategoryAxis xAxis;
    @FXML private NumberAxis yAxis;

    @FXML private VBox alertsContainer;
    @FXML private VBox recentOrdersContainer;

    @FXML
    public void initialize() {
        setupChartShell();
        loadDashboardKpis();
        loadSalesTrend();
        loadLowStockAlerts();
        loadRecentOrders();
    }

    private void loadDashboardKpis() {
        ApiClient.getInstance().getAsync("/api/v1/reports/dashboard")
                .thenAccept(node -> Platform.runLater(() -> {
                    if (node == null || node.isMissingNode()) return;
                    BigDecimal todayTotal = decimal(node, "todaySalesTotal");
                    long todayCount = node.path("todaySalesCount").asLong(0);
                    long lowStock = node.path("lowStockItemsCount").asLong(0);
                    long overdue = node.path("overdueInstallmentsCount").asLong(0);
                    if (lblTodaySales != null) lblTodaySales.setText(formatMoney(todayTotal));
                    if (lblNewOrders != null) lblNewOrders.setText(String.valueOf(todayCount));
                    if (lblLowStock != null) lblLowStock.setText(String.valueOf(lowStock));
                    if (lblDelayedOrders != null) lblDelayedOrders.setText(String.valueOf(overdue));
                }))
                .exceptionally(ex -> { log.error("Dashboard KPIs failed: {}", ex.getMessage()); return null; });
    }

    private void setupChartShell() {
        if (salesChart == null) return;
        salesChart.setLegendVisible(false);
        salesChart.setAnimated(false);
        salesChart.setCreateSymbols(false);
    }

    private void loadSalesTrend() {
        ApiClient.getInstance().getAsync("/api/v1/reports/sales-trend?days=7")
                .thenAccept(node -> Platform.runLater(() -> {
                    if (salesChart == null || node == null || !node.isArray()) return;
                    XYChart.Series<String, Number> series = new XYChart.Series<>();
                    series.setName("المبيعات");
                    double maxVal = 0;
                    for (JsonNode point : node) {
                        String rawDate = point.path("date").asText();
                        BigDecimal total = decimal(point, "total");
                        double v = total.doubleValue();
                        if (v > maxVal) maxVal = v;
                        String label;
                        try { label = LocalDate.parse(rawDate).format(DATE_FMT); }
                        catch (Exception e) { label = rawDate; }
                        series.getData().add(new XYChart.Data<>(label, v));
                    }
                    salesChart.getData().clear();
                    salesChart.getData().add(series);
                    if (yAxis != null) {
                        yAxis.setAutoRanging(false);
                        double upper = maxVal > 0 ? Math.ceil(maxVal * 1.2 / 1000) * 1000 : 10000;
                        yAxis.setLowerBound(0);
                        yAxis.setUpperBound(upper);
                        yAxis.setTickUnit(upper / 4);
                    }
                }))
                .exceptionally(ex -> { log.error("Sales trend failed: {}", ex.getMessage()); return null; });
    }

    private void loadLowStockAlerts() {
        ApiClient.getInstance().getAsync("/api/v1/stock/low?threshold=5")
                .thenAccept(node -> Platform.runLater(() -> {
                    if (alertsContainer == null || node == null || !node.isArray()) return;
                    alertsContainer.getChildren().clear();
                    int shown = 0;
                    for (JsonNode sb : node) {
                        if (shown >= 5) break;
                        alertsContainer.getChildren().add(createAlertRow(
                            sb.path("productNameAr").asText("منتج"),
                            sb.path("productSku").asText(""),
                            sb.path("warehouseName").asText(""),
                            sb.path("quantityAvailable").asInt(0)
                        ));
                        shown++;
                    }
                    if (shown == 0) {
                        Label empty = new Label("لا توجد تنبيهات مخزون حالياً ✅");
                        empty.setStyle("-fx-text-fill: #10B981; -fx-padding: 20;");
                        alertsContainer.getChildren().add(empty);
                    }
                }))
                .exceptionally(ex -> { log.error("Low stock failed: {}", ex.getMessage()); return null; });
    }

    private HBox createAlertRow(String title, String sku, String warehouse, int remaining) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_RIGHT);
        row.setStyle("-fx-padding: 10 0; -fx-border-color: #F1F5F9; -fx-border-width: 0 0 1 0;");
        String badgeColor = remaining <= 2 ? "badge-low-stock" : "badge-delivery";
        Label badge = new Label("متبقي " + remaining);
        badge.getStyleClass().addAll("badge-pill", badgeColor);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        VBox texts = new VBox(3);
        texts.setAlignment(Pos.CENTER_RIGHT);
        Label lblTitle = new Label(title);
        lblTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #1E293B;");
        Label lblSub = new Label((sku.isBlank() ? "" : sku) + (warehouse.isBlank() ? "" : " • " + warehouse));
        lblSub.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
        texts.getChildren().addAll(lblTitle, lblSub);
        row.getChildren().addAll(badge, spacer, texts);
        return row;
    }

    private void loadRecentOrders() {
        ApiClient.getInstance().getAsync("/api/v1/sales?size=5&sort=saleDate,desc")
                .thenAccept(node -> Platform.runLater(() -> {
                    if (recentOrdersContainer == null || node == null) return;
                    JsonNode content = node.path("content");
                    if (!content.isArray()) return;
                    recentOrdersContainer.getChildren().clear();
                    for (JsonNode sale : content) {
                        String invoice = sale.path("invoiceNumber").asText("—");
                        String customer = sale.path("customerName").asText("زبون عابر");
                        BigDecimal total = decimal(sale, "grandTotal");
                        String payStatus = sale.path("paymentStatus").asText("PAID");
                        String saleType = sale.path("saleType").asText("CASH");
                        String dateStr = "";
                        if (sale.hasNonNull("saleDate")) {
                            try { dateStr = LocalDate.parse(sale.get("saleDate").asText().substring(0, 10)).format(DATE_FMT); }
                            catch (Exception ignored) {}
                        }
                        recentOrdersContainer.getChildren().add(
                            createOrderRow(invoice, customer, total, payStatus, saleType, dateStr));
                    }
                    if (content.isEmpty()) {
                        Label empty = new Label("لا توجد مبيعات بعد");
                        empty.setStyle("-fx-text-fill: #64748B; -fx-padding: 20;");
                        recentOrdersContainer.getChildren().add(empty);
                    }
                }))
                .exceptionally(ex -> { log.error("Recent orders failed: {}", ex.getMessage()); return null; });
    }

    private HBox createOrderRow(String invoice, String customer, BigDecimal amount,
                                String payStatus, String saleType, String date) {
        HBox row = new HBox(14);
        row.setAlignment(Pos.CENTER_RIGHT);
        row.setStyle("-fx-padding: 12 8; -fx-border-color: #F1F5F9; -fx-border-width: 0 0 1 0;");
        Label lblDate = new Label(date);
        lblDate.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B;");
        lblDate.setPrefWidth(90);
        lblDate.setAlignment(Pos.CENTER_RIGHT);
        String statusText; String statusClass;
        switch (saleType) {
            case "INSTALLMENT" -> { statusText = "تقسيط"; statusClass = "badge-new"; }
            case "CREDIT" -> { statusText = "دين"; statusClass = "badge-delivery"; }
            default -> {
                if ("PAID".equals(payStatus)) { statusText = "مدفوع"; statusClass = "badge-paid"; }
                else if ("PARTIAL".equals(payStatus)) { statusText = "جزئي"; statusClass = "badge-delivery"; }
                else { statusText = "غير مدفوع"; statusClass = "badge-low-stock"; }
            }
        }
        Label lblStatus = new Label(statusText);
        lblStatus.getStyleClass().addAll("badge-pill", statusClass);
        HBox statusBox = new HBox(lblStatus);
        statusBox.setPrefWidth(90);
        statusBox.setAlignment(Pos.CENTER);
        Label lblAmount = new Label(formatMoney(amount) + " دج");
        lblAmount.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #1E293B;");
        lblAmount.setPrefWidth(130);
        lblAmount.setAlignment(Pos.CENTER_RIGHT);
        Label lblCustomer = new Label(customer);
        lblCustomer.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #1E293B;");
        lblCustomer.setPrefWidth(150);
        lblCustomer.setAlignment(Pos.CENTER_RIGHT);
        Label lblInvoice = new Label(invoice);
        lblInvoice.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B;");
        lblInvoice.setPrefWidth(140);
        lblInvoice.setAlignment(Pos.CENTER_RIGHT);
        row.getChildren().addAll(lblDate, statusBox, lblAmount, lblCustomer, lblInvoice);
        return row;
    }

    private BigDecimal decimal(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) return BigDecimal.ZERO;
        try { return new BigDecimal(node.get(field).asText()); }
        catch (Exception e) { return BigDecimal.ZERO; }
    }

    private String formatMoney(BigDecimal v) {
        if (v == null) v = BigDecimal.ZERO;
        return v.setScale(0, RoundingMode.HALF_UP).toPlainString();
    }
}