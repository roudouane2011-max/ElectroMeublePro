package com.electrofurniture.desktop.ui.warehouses;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.electrofurniture.desktop.core.i18n.RtlUtil;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import com.fasterxml.jackson.databind.JsonNode;
import com.electrofurniture.desktop.ui.warehouses.wizard.WarehouseWizardDialog;
import javafx.stage.Stage;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.util.StringConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class WarehousesController {

    private static final Logger log = LoggerFactory.getLogger(WarehousesController.class);

    @FXML private TableView<WarehouseRow> tableWarehouses;
    @FXML private TableColumn<WarehouseRow, String> colName;
    @FXML private TableColumn<WarehouseRow, String> colType;
    @FXML private TableColumn<WarehouseRow, String> colAddress;
    @FXML private TableColumn<WarehouseRow, Label> colActive;
    @FXML private TableColumn<WarehouseRow, HBox> colActions;
    @FXML private Label lblCount;

    private final ObservableList<WarehouseRow> rows = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        setupColumns();
        tableWarehouses.setItems(rows);
        loadData();
    }

    private void setupColumns() {
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().name));
        colType.setCellValueFactory(c -> new SimpleStringProperty(localType(c.getValue().locationType)));
        colAddress.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().address != null ? c.getValue().address : "—"));

        colActive.setCellValueFactory(c -> {
            boolean active = c.getValue().active;
            Label lbl = new Label(active ? "✅ نشط" : "⛔ معطل");
            lbl.setStyle(active
                    ? "-fx-text-fill: #10B981; -fx-font-weight: bold;"
                    : "-fx-text-fill: #DC2626; -fx-font-weight: bold;");
            return new SimpleObjectProperty<>(lbl);
        });

        colActions.setCellValueFactory(c -> {
            WarehouseRow w = c.getValue();
            HBox box = new HBox(6);
            box.setAlignment(Pos.CENTER);

            Button btnEdit = new Button("✎");
            btnEdit.setStyle("-fx-background-color: #EFF6FF; -fx-text-fill: #1E6BFF; -fx-padding: 4 10; -fx-background-radius: 6; -fx-cursor: hand;");
            btnEdit.setTooltip(new Tooltip("تعديل"));
            btnEdit.setOnAction(e -> openDialog(w));

            Button btnToggle = new Button(w.active ? "⏸" : "▶");
            btnToggle.setStyle("-fx-background-color: #E0F2FE; -fx-text-fill: #0284C7; -fx-padding: 4 10; -fx-background-radius: 6; -fx-cursor: hand;");
            btnToggle.setTooltip(new Tooltip(w.active ? "تعطيل" : "تنشيط"));
            btnToggle.setOnAction(e -> toggleActive(w));

            box.getChildren().addAll(btnEdit, btnToggle);
            return new SimpleObjectProperty<>(box);
        });
    }

    @FXML
    public void loadData() {
        ApiClient.getInstance().getAsync("/api/v1/warehouses", JsonNode.class)
                .thenAccept(node -> Platform.runLater(() -> {
                    rows.clear();
                    if (node != null && node.isArray()) {
                        for (JsonNode w : node) {
                            WarehouseRow r = new WarehouseRow();
                            r.id = UUID.fromString(w.path("id").asText());
                            r.name = w.path("name").asText("");
                            r.locationType = w.path("locationType").asText("MAIN_STORE");
                            r.address = w.path("address").asText("");
                            r.active = w.path("active").asBoolean(true);
                            rows.add(r);
                        }
                    }
                    if (lblCount != null)
                        lblCount.setText(rows.size() + " مستودع");
                }))
                .exceptionally(ex -> {
                    log.error("Load warehouses failed: {}", ex.getMessage());
                    return null;
                });
    }

    @FXML
    public void handleAddWarehouse() {
        Stage owner = tableWarehouses != null && tableWarehouses.getScene() != null
                ? (Stage) tableWarehouses.getScene().getWindow()
                : null;
        WarehouseWizardDialog wizard = new WarehouseWizardDialog(owner, (v) -> loadData());
        wizard.show();
    }

    private void openDialog(WarehouseRow existing) {
        boolean isNew = existing == null;
        Dialog<Map<String, Object>> d = new Dialog<>();
        d.setTitle(isNew ? "➕ مستودع جديد" : "✎ تعديل المستودع");
        d.setHeaderText(isNew ? "أدخل بيانات المستودع الجديد" : "عدّل بيانات المستودع");

        ButtonType saveBtn = new ButtonType(isNew ? "إنشاء" : "حفظ", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane g = new GridPane();
        g.setHgap(10); g.setVgap(12);
        g.setPadding(new Insets(20));

        TextField txtName = new TextField();
        ComboBox<String> cbType = new ComboBox<>();
        cbType.getItems().addAll("MAIN_STORE", "WAREHOUSE", "DISPLAY_AREA", "RESERVED_AREA", "OTHER");
        cbType.setConverter(new StringConverter<>() {
            @Override
            public String toString(String object) {
                return localType(object);
            }
            @Override
            public String fromString(String string) { return string; }
        });
        cbType.setValue(isNew ? "MAIN_STORE" : existing.locationType);
        TextField txtAddress = new TextField();

        if (!isNew) {
            txtName.setText(existing.name);
            txtAddress.setText(existing.address);
        }

        g.add(new Label("اسم المستودع:"), 0, 0); g.add(txtName, 1, 0);
        g.add(new Label("النوع:"), 0, 1); g.add(cbType, 1, 1);
        g.add(new Label("العنوان:"), 0, 2); g.add(txtAddress, 1, 2);

        d.getDialogPane().setContent(g);
        ThemeManager.styleDialog(d);

        d.setResultConverter(btn -> {
            if (btn == saveBtn) {
                if (txtName.getText().trim().isEmpty()) {
                    showError("اسم المستودع مطلوب");
                    return null;
                }
                Map<String, Object> m = new HashMap<>();
                m.put("name", txtName.getText().trim());
                m.put("locationType", cbType.getValue());
                m.put("address", txtAddress.getText().trim());
                return m;
            }
            return null;
        });

        d.showAndWait().ifPresent(req -> {
            if (isNew) {
                ApiClient.getInstance().postAsync("/api/v1/warehouses", req, JsonNode.class)
                        .thenAccept(res -> Platform.runLater(this::loadData))
                        .exceptionally(ex -> {
                            Platform.runLater(() -> showError("فشل: " + ex.getMessage()));
                            return null;
                        });
            } else {
                // For update, we do PUT /warehouses/{id}
                ApiClient.getInstance().putAsync("/api/v1/warehouses/" + existing.id, req, JsonNode.class)
                        .thenAccept(res -> Platform.runLater(this::loadData))
                        .exceptionally(ex -> {
                            Platform.runLater(() -> showError("فشل التعديل: " + ex.getMessage()));
                            return null;
                        });
            }
        });
    }

    private void toggleActive(WarehouseRow w) {
        // Simplest: DELETE endpoint if exists, else PUT
        Alert c = new Alert(Alert.AlertType.CONFIRMATION);
        c.setTitle(w.active ? "تعطيل المستودع" : "تنشيط المستودع");
        c.setHeaderText(w.active ? "تعطيل: " + w.name + "؟" : "تنشيط: " + w.name + "؟");
        ThemeManager.styleDialog(c);

        c.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                new Thread(() -> {
                    try {
                        ApiClient.getInstance().delete("/api/v1/warehouses/" + w.id);
                        Platform.runLater(this::loadData);
                    } catch (Exception ex) {
                        Platform.runLater(() -> showError("فشل: " + ex.getMessage()));
                    }
                }).start();
            }
        });
    }

    private void showError(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        ThemeManager.styleDialog(a);
        a.showAndWait();
    }

    public static String localType(String t) {
        if (t == null) return "";
        return switch (t) {
            case "MAIN_STORE" -> "المستودع الرئيسي";
            case "WAREHOUSE" -> "مستودع";
            case "DISPLAY_AREA" -> "منطقة عرض";
            case "RESERVED_AREA" -> "منطقة محجوزة";
            default -> "أخرى";
        };
    }

    public static class WarehouseRow {
        public UUID id;
        public String name;
        public String locationType;
        public String address;
        public boolean active;
    }
}