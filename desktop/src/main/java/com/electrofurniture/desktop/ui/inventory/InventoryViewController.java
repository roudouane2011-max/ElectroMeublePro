package com.electrofurniture.desktop.ui.inventory;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.electrofurniture.desktop.core.i18n.I18n;
import com.electrofurniture.desktop.core.i18n.RtlUtil;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import com.electrofurniture.desktop.ui.products.wizard.ProductWizardDialog;
import com.electrofurniture.desktop.model.InventoryProduct;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

public class InventoryViewController {

    private static final Logger log = LoggerFactory.getLogger(InventoryViewController.class);

    @FXML private Button btnAddProduct;
    @FXML private Button btnRefresh;
    @FXML private ComboBox<WarehouseItem> cbWarehouseFilter;
    @FXML private ComboBox<String> cbStatusFilter;
    @FXML private TextField txtSearch;

    @FXML private Label lblTotalProducts;
    @FXML private Label lblAvailable;
    @FXML private Label lblMedium;
    @FXML private Label lblLow;

    @FXML private TableView<StockRow> tableProducts;
    @FXML private TableColumn<StockRow, String> colActions;
    @FXML private TableColumn<StockRow, String> colLevel;
    @FXML private TableColumn<StockRow, String> colAvailable;
    @FXML private TableColumn<StockRow, String> colWarehouse;
    @FXML private TableColumn<StockRow, String> colCategory;
    @FXML private TableColumn<StockRow, String> colSku;
    @FXML private TableColumn<StockRow, String> colName;

    private final ObservableList<StockRow> rows = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        setupComboBoxes();
        setupColumns();
        tableProducts.setItems(rows);
        loadWarehouses();
        loadData();
    }

    private void setupComboBoxes() {
        if (cbStatusFilter != null) {
            cbStatusFilter.getItems().addAll("الكل", "متوفر", "متوسط", "منخفض");
            cbStatusFilter.setValue("الكل");
        }
    }

    private void setupColumns() {
        colSku.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().sku));
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().name));
        colCategory.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().category));
        colWarehouse.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().warehouse));
        colAvailable.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().quantity)));

        colLevel.setCellValueFactory(c -> {
            String level = c.getValue().level;
            String label = switch (level) {
                case "LOW" -> "⚠️ منخفض";
                case "MEDIUM" -> "🔹 متوسط";
                default -> "✅ متوفر";
            };
            return new SimpleStringProperty(label);
        });

        colLevel.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                StockRow r = getTableView().getItems().get(getIndex());
                switch (r.level) {
                    case "LOW" -> setStyle("-fx-text-fill: #DC2626; -fx-font-weight: bold;");
                    case "MEDIUM" -> setStyle("-fx-text-fill: #0284C7; -fx-font-weight: bold;");
                    default -> setStyle("-fx-text-fill: #059669; -fx-font-weight: bold;");
                }
            }
        });

        colActions.setCellValueFactory(c -> new SimpleStringProperty(""));
        colActions.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) { setGraphic(null); return; }

                StockRow r = getTableView().getItems().get(getIndex());
                HBox box = new HBox(6);
                box.setAlignment(Pos.CENTER);

                Button btnAdjust = new Button("✎ تسوية");
                btnAdjust.setStyle("-fx-background-color: #EFF6FF; -fx-text-fill: #1E6BFF; -fx-padding: 4 10; -fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 11px;");
                btnAdjust.setOnAction(e -> openAdjustDialog(r));

                box.getChildren().add(btnAdjust);
                setGraphic(box);
            }
        });
    }

    private void loadWarehouses() {
        ApiClient.getInstance().getAsync("/api/v1/warehouses", JsonNode.class)
                .thenAccept(node -> Platform.runLater(() -> {
                    cbWarehouseFilter.getItems().clear();
                    WarehouseItem all = new WarehouseItem();
                    all.id = null;
                    all.name = "جميع المستودعات";
                    cbWarehouseFilter.getItems().add(all);

                    if (node != null && node.isArray()) {
                        for (JsonNode w : node) {
                            WarehouseItem wi = new WarehouseItem();
                            wi.id = UUID.fromString(w.path("id").asText());
                            wi.name = w.path("name").asText("");
                            cbWarehouseFilter.getItems().add(wi);
                        }
                    }
                    cbWarehouseFilter.setValue(all);
                }))
                .exceptionally(ex -> { log.warn("Load warehouses: {}", ex.getMessage()); return null; });
    }

    @FXML
    public void loadData() {
        ApiClient.getInstance().getAsync("/api/v1/products?size=300", JsonNode.class)
                .thenAccept(node -> Platform.runLater(() -> {
                    rows.clear();
                    if (node == null || !node.has("content")) { updateStats(); return; }

                    List<StockRow> allRows = new ArrayList<>();
                    for (JsonNode p : node.get("content")) {
                        StockRow r = new StockRow();
                        r.productId = p.path("id").asText("");
                        r.sku = p.path("sku").asText("");
                        r.name = p.path("nameAr").asText("—");
                        r.category = p.has("category") ? p.get("category").path("nameAr").asText("") : "";
                        r.warehouse = "—";
                        r.quantity = p.has("stockAvailable") ? p.get("stockAvailable").asInt(0) : 0;
                        r.level = computeLevel(r.quantity);
                        allRows.add(r);
                    }

                    // Filter by search
                    String search = txtSearch != null && txtSearch.getText() != null
                            ? txtSearch.getText().trim().toLowerCase() : "";
                    if (!search.isEmpty()) {
                        allRows.removeIf(r -> !r.name.toLowerCase().contains(search)
                                && !r.sku.toLowerCase().contains(search));
                    }

                    // Filter by status
                    String status = cbStatusFilter != null ? cbStatusFilter.getValue() : "الكل";
                    if (status != null) {
                        switch (status) {
                            case "متوفر" -> allRows.removeIf(r -> !"OK".equals(r.level));
                            case "متوسط" -> allRows.removeIf(r -> !"MEDIUM".equals(r.level));
                            case "منخفض" -> allRows.removeIf(r -> !"LOW".equals(r.level));
                        }
                    }

                    rows.setAll(allRows);
                    updateStats();
                }))
                .exceptionally(ex -> {
                    log.error("Load inventory failed: {}", ex.getMessage());
                    return null;
                });
    }

    private String computeLevel(int qty) {
        if (qty <= 5) return "LOW";
        if (qty <= 20) return "MEDIUM";
        return "OK";
    }

    private void updateStats() {
        int total = rows.size();
        int low = 0, medium = 0, ok = 0;
        for (StockRow r : rows) {
            switch (r.level) {
                case "LOW" -> low++;
                case "MEDIUM" -> medium++;
                default -> ok++;
            }
        }
        if (lblTotalProducts != null) lblTotalProducts.setText(String.valueOf(total));
        if (lblAvailable != null) lblAvailable.setText(String.valueOf(ok));
        if (lblMedium != null) lblMedium.setText(String.valueOf(medium));
        if (lblLow != null) lblLow.setText(String.valueOf(low));
    }

    @FXML
    public void handleAddProduct() {
        try {
            Stage owner = btnAddProduct != null && btnAddProduct.getScene() != null
                    ? (Stage) btnAddProduct.getScene().getWindow()
                    : null;

            ProductWizardDialog wizard = new ProductWizardDialog(owner, (InventoryProduct p) -> {
                // After product is created, reload the inventory list
                loadData();
            });
            wizard.show();
        } catch (Exception e) {
            log.error("Failed to open ProductWizardDialog: {}", e.getMessage(), e);
            Alert a = new Alert(Alert.AlertType.ERROR,
                    "فشل فتح معالج إضافة المنتج: " + e.getMessage(),
                    ButtonType.OK);
            ThemeManager.styleDialog(a);
            a.showAndWait();
        }
    }

    private void openAdjustDialog(StockRow r) {
        TextInputDialog dialog = new TextInputDialog("0");
        dialog.setTitle("تسوية سريعة للمخزون");
        dialog.setHeaderText("المنتج: " + r.name + "\nالكمية الحالية: " + r.quantity + "\nأدخل فارق الكمية المراد تسويته (مثال: +5 أو -2):");
        dialog.setContentText("فارق الكمية:");
        ThemeManager.styleDialog(dialog);

        Optional<String> result = dialog.showAndWait();
        if (result.isPresent() && !result.get().trim().isEmpty()) {
            try {
                int change = Integer.parseInt(result.get().trim().replace("+", ""));
                if (change == 0) return;

                ApiClient.getInstance().getAsync("/api/v1/warehouses", JsonNode.class)
                        .thenAccept(whList -> {
                            if (whList != null && whList.isArray() && whList.size() > 0) {
                                String whId = whList.get(0).path("id").asText();
                                Map<String, Object> req = new HashMap<>();
                                req.put("productId", r.productId);
                                req.put("warehouseId", whId);
                                req.put("quantityChange", change);
                                req.put("notes", "تسوية سريعة من شاشة المخزون");

                                ApiClient.getInstance().postAsync("/api/v1/stock/adjust", req, Void.class)
                                        .thenAccept(v -> Platform.runLater(this::loadData))
                                        .exceptionally(ex -> {
                                            Platform.runLater(() -> {
                                                Alert err = new Alert(Alert.AlertType.ERROR,
                                                        "فشلت عملية التسوية: " + ex.getMessage(),
                                                        ButtonType.OK);
                                                ThemeManager.styleDialog(err);
                                                err.showAndWait();
                                            });
                                            return null;
                                        });
                            }
                        });
            } catch (NumberFormatException nfe) {
                Alert err = new Alert(Alert.AlertType.WARNING,
                        "يرجى إدخال رقم صحيح لفارق الكمية",
                        ButtonType.OK);
                ThemeManager.styleDialog(err);
                err.showAndWait();
            }
        }
    }

    public static class WarehouseItem {
        public UUID id;
        public String name;
        @Override public String toString() { return name != null ? name : "—"; }
    }

    public static class StockRow {
        public String productId;
        public String sku;
        public String name;
        public String category;
        public String warehouse;
        public int quantity;
        public String level; // OK | MEDIUM | LOW
    }
}