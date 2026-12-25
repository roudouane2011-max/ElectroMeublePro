package com.electrofurniture.desktop.ui.zakat;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.electrofurniture.desktop.core.i18n.RtlUtil;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class ZakatController {

    private static final Logger log = LoggerFactory.getLogger(ZakatController.class);

    @FXML private TextField txtGoldPrice;
    @FXML private Label lblStockValue;
    @FXML private Label lblReceivables;
    @FXML private Label lblPayables;
    @FXML private Label lblNetBase;
    @FXML private Label lblNisabThreshold;
    @FXML private Label lblNisabReached;
    @FXML private Label lblZakatDue;
    @FXML private Label lblRate;

    @FXML
    public void initialize() {
        if (txtGoldPrice != null) {
            txtGoldPrice.textProperty().addListener((o, ov, nv) -> recompute());
        }
        Platform.runLater(this::recompute);
    }

    @FXML
    public void handleCompute() {
        recompute();
    }

    private void recompute() {
        BigDecimal gold = parse(txtGoldPrice != null ? txtGoldPrice.getText() : null);
        ApiClient.getInstance().getAsync("/api/v1/reports/zakat?goldPricePerGram=" + gold.toPlainString())
                .thenAccept(node -> Platform.runLater(() -> updateUi(node)))
                .exceptionally(ex -> {
                    log.error("Zakat compute failed: {}", ex.getMessage());
                    return null;
                });
    }

    private void updateUi(JsonNode n) {
        if (n == null) return;
        BigDecimal stock = decimal(n, "stockCostValue");
        BigDecimal recv = decimal(n, "customerReceivables");
        BigDecimal pay = decimal(n, "supplierPayables");
        BigDecimal base = decimal(n, "netZakatBase");
        BigDecimal nisab = decimal(n, "nisabThreshold");
        boolean reached = n.path("nisabReached").asBoolean(false);
        BigDecimal zakat = decimal(n, "zakatDue");

        if (lblStockValue != null) lblStockValue.setText(fmt(stock) + " دج");
        if (lblReceivables != null) lblReceivables.setText(fmt(recv) + " دج");
        if (lblPayables != null) lblPayables.setText(fmt(pay) + " دج");
        if (lblNetBase != null) lblNetBase.setText(fmt(base) + " دج");
        if (lblNisabThreshold != null) lblNisabThreshold.setText(fmt(nisab) + " دج");
        if (lblRate != null) lblRate.setText("2.5%");

        if (lblNisabReached != null) {
            lblNisabReached.setText(reached ? "نعم ✅" : "لا");
            lblNisabReached.setStyle(reached
                    ? "-fx-text-fill: #10B981; -fx-font-weight: bold; -fx-font-size: 15px;"
                    : "-fx-text-fill: #94A3B8; -fx-font-size: 15px;");
        }

        if (lblZakatDue != null) {
            lblZakatDue.setText(fmt(zakat) + " دج");
            lblZakatDue.setStyle(reached
                    ? "-fx-text-fill: #DC2626; -fx-font-size: 28px; -fx-font-weight: bold;"
                    : "-fx-text-fill: #94A3B8; -fx-font-size: 28px; -fx-font-weight: bold;");
        }
    }

    private BigDecimal parse(String s) {
        if (s == null || s.isBlank()) return BigDecimal.ZERO;
        try { return new BigDecimal(s.trim()); } catch (Exception e) { return BigDecimal.ZERO; }
    }

    private BigDecimal decimal(JsonNode n, String field) {
        if (n == null || !n.hasNonNull(field)) return BigDecimal.ZERO;
        try { return new BigDecimal(n.get(field).asText()); } catch (Exception e) { return BigDecimal.ZERO; }
    }

    private String fmt(BigDecimal v) {
        if (v == null) v = BigDecimal.ZERO;
        return v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}