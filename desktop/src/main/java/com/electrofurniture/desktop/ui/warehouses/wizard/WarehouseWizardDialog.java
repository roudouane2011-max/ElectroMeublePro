package com.electrofurniture.desktop.ui.warehouses.wizard;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.electrofurniture.desktop.core.i18n.RtlUtil;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import com.electrofurniture.desktop.ui.wizard.WizardDialogBase;
import com.electrofurniture.desktop.ui.wizard.WizardStyles;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import com.electrofurniture.desktop.ui.warehouses.WarehousesController;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public class WarehouseWizardDialog extends WizardDialogBase {

    private final Consumer<Void> onCreated;

    private final TextField txtName = new TextField();
    private final ComboBox<String> cbType = new ComboBox<>();
    private final TextField txtAddress = new TextField();
    private final TextField txtCity = new TextField();

    public WarehouseWizardDialog(Stage owner, Consumer<Void> onCreated) {
        super(owner, "📦  إضافة مستودع جديد", 2,
                new String[]{"المعلومات الأساسية", "العنوان"});
        this.onCreated = onCreated;
        buildUI();
    }

    @Override
    protected VBox[] createStepPanes() {
        return new VBox[]{ buildStep1(), buildStep2() };
    }

    private VBox buildStep1() {
        VBox v = WizardStyles.createStepCard("1. بيانات المستودع الأساسية");
        GridPane g = WizardStyles.createFormGrid();
        txtName.setPromptText("مثال: المستودع الرئيسي");
        cbType.getItems().addAll("MAIN_STORE", "WAREHOUSE", "DISPLAY_AREA", "RESERVED_AREA", "OTHER");
        cbType.setConverter(new StringConverter<>() {
            @Override
            public String toString(String object) {
                return WarehousesController.localType(object);
            }
            @Override
            public String fromString(String string) { return string; }
        });
        cbType.setValue("MAIN_STORE");
        WizardStyles.addFormField(g, 0, 0, "اسم المستودع *", txtName);
        WizardStyles.addFormField(g, 0, 1, "النوع", cbType);
        v.getChildren().add(g);
        return v;
    }

    private VBox buildStep2() {
        VBox v = WizardStyles.createStepCard("2. موقع المستودع");
        GridPane g = WizardStyles.createFormGrid();
        txtAddress.setPromptText("الشارع، الحي، الرقم");
        txtCity.setPromptText("المدينة / الولاية");
        WizardStyles.addFormField(g, 0, 0, "العنوان", txtAddress);
        WizardStyles.addFormField(g, 0, 1, "المدينة", txtCity);
        v.getChildren().add(g);
        return v;
    }

    @Override
    protected boolean validateCurrentStep() {
        if (currentStep == 1 && txtName.getText().trim().isEmpty()) {
            showError("اسم المستودع مطلوب");
            return false;
        }
        return true;
    }

    @Override
    protected void onFinish() {
        Map<String, Object> map = new HashMap<>();
        map.put("name", txtName.getText().trim());
        map.put("locationType", cbType.getValue());
        map.put("address", (txtAddress.getText() + " " + txtCity.getText()).trim());

        ApiClient.getInstance().postAsync("/api/v1/warehouses", map, JsonNode.class)
                .thenAccept(res -> Platform.runLater(() -> {
                    if (onCreated != null) onCreated.accept(null);
                    stage.close();
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> showError("فشل: " + ex.getMessage()));
                    return null;
                });
    }

    private void showError(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        ThemeManager.styleDialog(a);
        a.showAndWait();
    }
}