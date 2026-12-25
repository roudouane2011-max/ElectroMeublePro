package com.electrofurniture.desktop.ui.stockcount;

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
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.util.converter.IntegerStringConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class StockCountController {

    private static final Logger log = LoggerFactory.getLogger(StockCountController.class);
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

    @FXML private ComboBox<WarehouseItem> cbWarehouse;
    @FXML private Button btnCreateSession;
    @FXML private Button btnRefresh;
    @FXML private Button btnRecord;
    @FXML private Button btnFinalize;
    @FXML private Button btnCancel;

    @FXML private Label lblSessionInfo;
    @FXML private Label lblStatusBadge;
    @FXML private Label lblTotalItems;
    @FXML private Label lblWithDiff;
    @FXML private Label lblShortage;
    @FXML private Label lblSurplus;

    @FXML private TableView<CountItemRow> tableItems;
    @FXML private TableColumn<CountItemRow, String> colSku;
    @FXML private TableColumn<CountItemRow, String> colName;
    @FXML private TableColumn<CountItemRow, Integer> colExpected;
    @FXML private TableColumn<CountItemRow, Integer> colCounted;
    @FXML private TableColumn<CountItemRow, String> colDiff;
    @FXML private TableColumn<CountItemRow, String> colNotes;

    private final ObservableList<CountItemRow> items = FXCollections.observableArrayList();
    private UUID currentCountId = null;
    private String currentStatus = null;

    @FXML
    public void initialize() {
        setupTable();
        loadWarehouses();
    }

    private void setupTable() {
        tableItems.setItems(items);
        tableItems.setEditable(true);

        colSku.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().sku));
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().name));
        colExpected.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().expected));

        // Editable counted column
        colCounted.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().counted));
        colCounted.setCellFactory(TextFieldTableCell.forTableColumn(new IntegerStringConverter()));
        colCounted.setOnEditCommit(e -> {
            CountItemRow row = e.getRowValue();
            row.counted = e.getNewValue();
            row.recomputeDiff();
            tableItems.refresh();
            updateStats();
        });

        colDiff.setCellValueFactory(c -> {
            CountItemRow row = c.getValue();
            if (row.diff == null) return new SimpleStringProperty("—");
            String text = (row.diff > 0 ? "+" : "") + row.diff;
            return new SimpleStringProperty(text);
        });

        colDiff.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    CountItemRow row = getTableView().getItems().get(getIndex());
                    if (row.diff == null) setStyle("-fx-text-fill: #94A3B8;");
                    else if (row.diff == 0) setStyle("-fx-text-fill: #10B981; -fx-font-weight: bold;");
                    else if (row.diff > 0) setStyle("-fx-text-fill: #1E6BFF; -fx-font-weight: bold;");
                    else setStyle("-fx-text-fill: #DC2626; -fx-font-weight: bold;");
                }
            }
        });

        colNotes.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().notes));
        colNotes.setCellFactory(TextFieldTableCell.forTableColumn());
        colNotes.setOnEditCommit(e -> {
            e.getRowValue().notes = e.getNewValue();
        });
    }

    private void loadWarehouses() {
        ApiClient.getInstance().getAsync("/api/v1/warehouses", JsonNode.class)
                .thenAccept(node -> Platform.runLater(() -> {
                    cbWarehouse.getItems().clear();
                    if (node != null && node.isArray()) {
                        for (JsonNode w : node) {
                            WarehouseItem wi = new WarehouseItem();
                            wi.id = UUID.fromString(w.path("id").asText());
                            wi.name = w.path("name").asText();
                            cbWarehouse.getItems().add(wi);
                        }
                        if (!cbWarehouse.getItems().isEmpty()) {
                            cbWarehouse.setValue(cbWarehouse.getItems().get(0));
                        }
                    }
                }))
                .exceptionally(ex -> {
                    log.error("Warehouse load failed: {}", ex.getMessage());
                    return null;
                });
    }

    @FXML
    public void handleCreateSession() {
        WarehouseItem wh = cbWarehouse.getValue();
        if (wh == null) {
            Alert a = new Alert(Alert.AlertType.WARNING, "الرجاء اختيار المستودع أولًا", ButtonType.OK);
            ThemeManager.styleDialog(a);
            a.showAndWait();
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("بدء جرد جديد");
        confirm.setHeaderText("بدء جلسة جرد في: " + wh.name);
        confirm.setContentText("سيتم التقاط الرصيد المتوقع الحالي لكل منتج في هذا المستودع.");
        ThemeManager.styleDialog(confirm);

        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                Map<String, Object> req = new HashMap<>();
                req.put("warehouseId", wh.id.toString());
                req.put("includeZeroStock", false);
                req.put("notes", "جرد دوري");

                ApiClient.getInstance().postAsync("/api/v1/inventory-counts", req, JsonNode.class)
                        .thenAccept(res -> Platform.runLater(() -> loadSession(res)))
                        .exceptionally(ex -> {
                            Platform.runLater(() -> {
                                Alert a = new Alert(Alert.AlertType.ERROR, "فشل: " + ex.getMessage(), ButtonType.OK);
                                ThemeManager.styleDialog(a);
                                a.showAndWait();
                            });
                            return null;
                        });
            }
        });
    }

    private void loadSession(JsonNode node) {
        if (node == null || node.isMissingNode()) return;

        currentCountId = UUID.fromString(node.path("id").asText());
        currentStatus = node.path("status").asText("DRAFT");

        if (lblSessionInfo != null) {
            String countNumber = node.path("countNumber").asText("—");
            String whName = node.path("warehouseName").asText("—");
            String started = "";
            if (node.hasNonNull("startedAt")) {
                try { started = DATE_FMT.format(Instant.parse(node.get("startedAt").asText())); }
                catch (Exception ignored) {}
            }
            lblSessionInfo.setText("جلسة: " + countNumber + " • " + whName + " • " + started);
        }

        if (lblStatusBadge != null) {
            String status = currentStatus;
            String label = switch (status) {
                case "DRAFT" -> "مسودة";
                case "IN_PROGRESS" -> "جاري الجرد";
                case "COMPLETED" -> "مكتمل";
                case "CANCELLED" -> "ملغى";
                default -> status;
            };
            lblStatusBadge.setText(label);
            lblStatusBadge.setStyle("-fx-font-weight: bold; -fx-padding: 4 12; -fx-background-radius: 6; " +
                    switch (status) {
                        case "COMPLETED" -> "-fx-background-color: #DCFCE7; -fx-text-fill: #059669;";
                        case "IN_PROGRESS" -> "-fx-background-color: #E0F2FE; -fx-text-fill: #0284C7;";
                        case "CANCELLED" -> "-fx-background-color: #F1F5F9; -fx-text-fill: #64748B;";
                        default -> "-fx-background-color: #EFF6FF; -fx-text-fill: #1E6BFF;";
                    });
        }

        // Load items
        items.clear();
        JsonNode itemsArr = node.path("items");
        if (itemsArr.isArray()) {
            for (JsonNode it : itemsArr) {
                CountItemRow row = new CountItemRow();
                row.productId = UUID.fromString(it.path("productId").asText());
                row.sku = it.path("productSku").asText("");
                row.name = it.path("productNameAr").asText("—");
                row.expected = it.path("expectedQty").asInt(0);
                row.counted = it.hasNonNull("countedQty") ? it.get("countedQty").asInt() : null;
                row.diff = it.hasNonNull("difference") ? it.get("difference").asInt() : null;
                row.notes = it.path("notes").asText("");
                items.add(row);
            }
        }

        updateStats();
        updateButtons();
    }

    private void updateStats() {
        int total = items.size();
        int withDiff = 0, shortage = 0, surplus = 0;

        for (CountItemRow r : items) {
            if (r.counted == null) continue;
            int d = r.counted - r.expected;
            if (d != 0) {
                withDiff++;
                if (d < 0) shortage += Math.abs(d);
                else surplus += d;
            }
        }

        if (lblTotalItems != null) lblTotalItems.setText(String.valueOf(total));
        if (lblWithDiff != null) lblWithDiff.setText(String.valueOf(withDiff));
        if (lblShortage != null) lblShortage.setText(String.valueOf(shortage));
        if (lblSurplus != null) lblSurplus.setText(String.valueOf(surplus));
    }

    private void updateButtons() {
        boolean canEdit = "DRAFT".equals(currentStatus) || "IN_PROGRESS".equals(currentStatus);
        boolean hasSession = currentCountId != null;

        if (btnRecord != null) btnRecord.setDisable(!canEdit);
        if (btnFinalize != null) btnFinalize.setDisable(!"IN_PROGRESS".equals(currentStatus));
        if (btnCancel != null) btnCancel.setDisable(!canEdit);
    }

    @FXML
    public void handleRecord() {
        if (currentCountId == null) return;

        List<Map<String, Object>> reqItems = new ArrayList<>();
        for (CountItemRow r : items) {
            if (r.counted == null) continue;
            Map<String, Object> it = new HashMap<>();
            it.put("productId", r.productId.toString());
            it.put("countedQty", r.counted);
            if (r.notes != null && !r.notes.isBlank()) it.put("notes", r.notes);
            reqItems.add(it);
        }

        if (reqItems.isEmpty()) {
            Alert a = new Alert(Alert.AlertType.WARNING, "لم تُدخل أي كمية بعد", ButtonType.OK);
            ThemeManager.styleDialog(a);
            a.showAndWait();
            return;
        }

        Map<String, Object> req = new HashMap<>();
        req.put("items", reqItems);

        ApiClient.getInstance().postAsync("/api/v1/inventory-counts/" + currentCountId + "/record", req, JsonNode.class)
                .thenAccept(res -> Platform.runLater(() -> {
                    loadSession(res);
                    showInfo("✅ تم حفظ الكميات — يمكنك المتابعة أو الاعتماد");
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> showError("فشل الحفظ: " + ex.getMessage()));
                    return null;
                });
    }

    @FXML
    public void handleFinalize() {
        if (currentCountId == null) return;

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("اعتماد الجرد");
        confirm.setHeaderText("هل أنت متأكد من اعتماد الجرد؟");
        confirm.setContentText("سيتم توليد حركات تسوية ADJUSTMENT لكل فرق بين الفعلي والمتوقع.\nهذا الإجراء لا يمكن التراجع عنه.");
        ThemeManager.styleDialog(confirm);

        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                ApiClient.getInstance().postAsync("/api/v1/inventory-counts/" + currentCountId + "/finalize",
                                new HashMap<>(), JsonNode.class)
                        .thenAccept(res -> Platform.runLater(() -> {
                            loadSession(res);
                            showInfo("✅ تم اعتماد الجرد وتوليد التسويات");
                        }))
                        .exceptionally(ex -> {
                            Platform.runLater(() -> showError("فشل الاعتماد: " + ex.getMessage()));
                            return null;
                        });
            }
        });
    }

    @FXML
    public void handleCancelSession() {
        if (currentCountId == null) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("إلغاء الجرد");
        confirm.setHeaderText("إلغاء جلسة الجرد الحالية؟");
        ThemeManager.styleDialog(confirm);
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                ApiClient.getInstance().postAsync("/api/v1/inventory-counts/" + currentCountId + "/cancel",
                                new HashMap<>(), JsonNode.class)
                        .thenAccept(res -> Platform.runLater(() -> {
                            loadSession(res);
                            showInfo("تم إلغاء الجلسة");
                        }))
                        .exceptionally(ex -> {
                            Platform.runLater(() -> showError("فشل: " + ex.getMessage()));
                            return null;
                        });
            }
        });
    }

    @FXML
    public void handleRefresh() {
        if (currentCountId == null) {
            cbWarehouse.getItems().clear();
            loadWarehouses();
            return;
        }
        ApiClient.getInstance().getAsync("/api/v1/inventory-counts/" + currentCountId, JsonNode.class)
                .thenAccept(node -> Platform.runLater(() -> loadSession(node)))
                .exceptionally(ex -> {
                    log.error("Refresh failed: {}", ex.getMessage());
                    return null;
                });
    }

    private void showInfo(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        ThemeManager.styleDialog(a);
        a.showAndWait();
    }

    private void showError(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        ThemeManager.styleDialog(a);
        a.showAndWait();
    }

    public static class WarehouseItem {
        public UUID id;
        public String name;
        @Override public String toString() { return name; }
    }

    public static class CountItemRow {
        public UUID productId;
        public String sku;
        public String name;
        public int expected;
        public Integer counted;
        public Integer diff;
        public String notes = "";

        public void recomputeDiff() {
            diff = (counted != null) ? (counted - expected) : null;
        }
    }
}