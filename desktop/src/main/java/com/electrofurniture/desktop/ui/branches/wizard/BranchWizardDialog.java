package com.electrofurniture.desktop.ui.branches.wizard;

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
import javafx.stage.Stage;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public class BranchWizardDialog extends WizardDialogBase {

    private final Consumer<Void> onCreated;

    private final TextField txtName = new TextField();
    private final TextField txtPhone = new TextField();
    private final TextField txtAddress = new TextField();
    private final TextField txtCode = new TextField();

    public BranchWizardDialog(Stage owner, Consumer<Void> onCreated) {
        super(owner, "🏢  إضافة فرع جديد", 2,
                new String[]{"بيانات الفرع", "العنوان والرمز"});
        this.onCreated = onCreated;
        buildUI();
    }

    @Override
    protected VBox[] createStepPanes() {
        return new VBox[]{ buildStep1(), buildStep2() };
    }

    private VBox buildStep1() {
        VBox v = WizardStyles.createStepCard("1. بيانات الفرع الأساسية");
        GridPane g = WizardStyles.createFormGrid();
        txtName.setPromptText("مثال: فرع وهران");
        txtPhone.setPromptText("041 xx xx xx");
        WizardStyles.addFormField(g, 0, 0, "اسم الفرع *", txtName);
        WizardStyles.addFormField(g, 0, 1, "الهاتف", txtPhone);
        v.getChildren().add(g);
        return v;
    }

    private VBox buildStep2() {
        VBox v = WizardStyles.createStepCard("2. العنوان ورمز الفرع");
        GridPane g = WizardStyles.createFormGrid();
        txtAddress.setPromptText("الشارع، المدينة");
        txtCode.setPromptText("اتركه فارغًا للتوليد التلقائي");
        WizardStyles.addFormField(g, 0, 0, "العنوان", txtAddress);
        WizardStyles.addFormField(g, 0, 1, "رمز الفرع", txtCode);
        v.getChildren().add(g);
        return v;
    }

    @Override
    protected boolean validateCurrentStep() {
        if (currentStep == 1 && txtName.getText().trim().isEmpty()) {
            showError("اسم الفرع مطلوب");
            return false;
        }
        return true;
    }

    @Override
    protected void onFinish() {
        Map<String, Object> map = new HashMap<>();
        map.put("name", txtName.getText().trim());
        map.put("phone", txtPhone.getText().trim());
        map.put("address", txtAddress.getText().trim());
        map.put("branchCode", txtCode.getText().trim());

        ApiClient.getInstance().postAsync("/api/v1/organization/branches", map, JsonNode.class)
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