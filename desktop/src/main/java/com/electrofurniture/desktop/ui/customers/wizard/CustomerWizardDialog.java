package com.electrofurniture.desktop.ui.customers.wizard;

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
import com.electrofurniture.desktop.ui.customers.CustomerProfileDialog;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import com.electrofurniture.desktop.model.CustomerItem;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public class CustomerWizardDialog extends WizardDialogBase {

    private final Consumer<Void> onCreated;
    private final Consumer<CustomerItem> onCustomerCreated;

    private final TextField txtName = new TextField();
    private final TextField txtPhone1 = new TextField();
    private final TextField txtPhone2 = new TextField();
    private final TextField txtEmail = new TextField();

    private final TextField txtAddress = new TextField();
    private final TextField txtWilaya = new TextField();
    private final TextField txtCity = new TextField();
    private final TextField txtMunicipality = new TextField();

    private final ComboBox<String> cbType = new ComboBox<>();
    private final TextField txtCreditLimit = new TextField("100000");
    private final TextField txtMonthlyIncome = new TextField("0");
    private final TextField txtProfession = new TextField();
    private final TextField txtEmployer = new TextField();

    public CustomerWizardDialog(Stage owner, Consumer<Void> onCreated) {
        this(owner, onCreated, null);
    }

    public CustomerWizardDialog(Stage owner, Consumer<CustomerItem> onCustomerCreated, boolean hasCustomer) {
        this(owner, null, onCustomerCreated);
    }

    public CustomerWizardDialog(Stage owner, Consumer<Void> onCreated, Consumer<CustomerItem> onCustomerCreated) {
        super(owner, "👥  إضافة عميل جديد", 3,
                new String[]{"المعلومات الأساسية", "العنوان", "الائتمان"});
        this.onCreated = onCreated;
        this.onCustomerCreated = onCustomerCreated;
        buildUI();
    }

    @Override
    protected VBox[] createStepPanes() {
        return new VBox[]{ buildStep1(), buildStep2(), buildStep3() };
    }

    private VBox buildStep1() {
        VBox v = WizardStyles.createStepCard("1. معلومات الاتصال الأساسية");
        GridPane g = WizardStyles.createFormGrid();
        txtName.setPromptText("مثال: أحمد محمد الأمين");
        txtPhone1.setPromptText("0660 xx xx xx");
        txtPhone2.setPromptText("اختياري");
        txtEmail.setPromptText("name@example.com");
        WizardStyles.addFormField(g, 0, 0, "الاسم الكامل *", txtName);
        WizardStyles.addFormField(g, 0, 1, "الهاتف الأساسي *", txtPhone1);
        WizardStyles.addFormField(g, 1, 0, "الهاتف الإضافي", txtPhone2);
        WizardStyles.addFormField(g, 1, 1, "البريد الإلكتروني", txtEmail);
        v.getChildren().add(g);
        return v;
    }

    private VBox buildStep2() {
        VBox v = WizardStyles.createStepCard("2. العنوان وموقع العميل");
        GridPane g = WizardStyles.createFormGrid();
        txtAddress.setPromptText("الشارع، رقم العمارة، الحي");
        txtWilaya.setPromptText("مثال: الجزائر، وهران، قسنطينة");
        txtCity.setPromptText("البلدية");
        WizardStyles.addFormField(g, 0, 0, "العنوان التفصيلي", txtAddress);
        WizardStyles.addFormField(g, 0, 1, "الولاية", txtWilaya);
        WizardStyles.addFormField(g, 1, 0, "البلدية", txtMunicipality);
        WizardStyles.addFormField(g, 1, 1, "المدينة", txtCity);
        v.getChildren().add(g);
        return v;
    }

    private VBox buildStep3() {
        VBox v = WizardStyles.createStepCard("3. نوع الحساب وسقف الائتمان");
        cbType.getItems().addAll("CLIENT_COMPTANT", "CLIENT_CREDIT", "CLIENT_FACILITES");
        cbType.setConverter(new StringConverter<>() {
            @Override
            public String toString(String object) {
                return CustomerProfileDialog.getCustomerTypeText(object);
            }
            @Override
            public String fromString(String string) { return string; }
        });
        cbType.setValue("CLIENT_COMPTANT");

        GridPane g = WizardStyles.createFormGrid();
        WizardStyles.addFormField(g, 0, 0, "نوع العميل", cbType);
        WizardStyles.addFormField(g, 0, 1, "سقف الائتمان (دج)", txtCreditLimit);
        WizardStyles.addFormField(g, 1, 0, "الدخل الشهري (دج)", txtMonthlyIncome);
        WizardStyles.addFormField(g, 1, 1, "المهنة", txtProfession);
        WizardStyles.addFormField(g, 2, 0, "جهة العمل", txtEmployer);
        v.getChildren().add(g);
        return v;
    }

    @Override
    protected boolean validateCurrentStep() {
        if (currentStep == 1) {
            if (txtName.getText().trim().isEmpty()) {
                showError("الاسم الكامل مطلوب");
                return false;
            }
            if (txtPhone1.getText().trim().isEmpty()) {
                showError("رقم الهاتف الأساسي مطلوب");
                return false;
            }
            if (txtPhone1.getText().trim().length() < 9) {
                showError("يرجى إدخال رقم هاتف صحيح (مثال: 0660123456)");
                return false;
            }
        }
        return true;
    }

    @Override
    protected void onFinish() {
        Map<String, Object> map = new HashMap<>();
        map.put("name", txtName.getText().trim());
        map.put("phone1", txtPhone1.getText().trim());
        map.put("phone2", txtPhone2.getText().trim());
        map.put("email", txtEmail.getText().trim());
        map.put("address", txtAddress.getText().trim());
        map.put("wilaya", txtWilaya.getText().trim());
        map.put("city", txtCity.getText().trim());
        map.put("municipality", txtMunicipality.getText().trim());
        map.put("customerType", cbType.getValue());
        map.put("profession", txtProfession.getText().trim());
        map.put("employer", txtEmployer.getText().trim());
        map.put("creditLimit", parseDec(txtCreditLimit.getText()));
        map.put("monthlyIncome", parseDec(txtMonthlyIncome.getText()));

        ApiClient.getInstance().postAsync("/api/v1/customers", map, JsonNode.class)
                .thenAccept(res -> Platform.runLater(() -> {
                    CustomerItem item = null;
                    if (res != null) {
                        item = new CustomerItem();
                        if (res.hasNonNull("id")) {
                            item.setId(UUID.fromString(res.path("id").asText()));
                        }
                        item.setName(res.path("name").asText(txtName.getText().trim()));
                        item.setPhone1(res.path("phone1").asText(txtPhone1.getText().trim()));
                        item.setCreditLimit(parseDec(res.path("creditLimit").asText(txtCreditLimit.getText())));
                        item.setCreditBalance(parseDec(res.path("creditBalance").asText("0")));
                    }
                    if (onCreated != null) onCreated.accept(null);
                    if (onCustomerCreated != null) onCustomerCreated.accept(item);
                    stage.close();
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> showError("فشل إنشاء العميل: " + ex.getMessage()));
                    return null;
                });
    }

    private BigDecimal parseDec(String s) {
        try { return new BigDecimal(s.trim()); } catch (Exception e) { return BigDecimal.ZERO; }
    }

    private void showError(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        ThemeManager.styleDialog(a);
        a.showAndWait();
    }
}