package com.electrofurniture.desktop.ui.users.wizard;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.electrofurniture.desktop.core.i18n.RtlUtil;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import com.electrofurniture.desktop.ui.wizard.WizardDialogBase;
import com.electrofurniture.desktop.ui.wizard.WizardStyles;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.util.*;
import java.util.function.Consumer;

public class UserWizardDialog extends WizardDialogBase {

    private final Consumer<Void> onCreated;

    // Step 1: Account inputs
    private final TextField txtUsername = new TextField();
    private final TextField txtFullName = new TextField();
    private final PasswordField txtPassword = new PasswordField();
    private final TextField txtPhone = new TextField();
    private final TextField txtEmail = new TextField();

    // Step 2: Role and page permissions
    private final ComboBox<String> cbRole = new ComboBox<>();
    private final Map<String, CheckBox> pageCheckBoxes = new LinkedHashMap<>();
    private boolean updatingPreset = false;

    public UserWizardDialog(Stage owner, Consumer<Void> onCreated) {
        super(owner, "🧑‍💼  إضافة مستخدم جديد وتحديد الصلاحيات", 2,
                new String[]{"بيانات الحساب", "صلاحيات الشاشات"});
        this.onCreated = onCreated;
        buildUI();
        if (stage != null) {
            stage.setWidth(860);
            stage.setHeight(680);
        }
    }

    @Override
    protected VBox[] createStepPanes() {
        return new VBox[]{ buildStep1(), buildStep2() };
    }

    private VBox buildStep1() {
        VBox v = WizardStyles.createStepCard("1. بيانات الحساب الأساسية");
        GridPane g = WizardStyles.createFormGrid();

        txtUsername.setPromptText("مثال: ahmed_pos");
        txtFullName.setPromptText("مثال: أحمد بوعلام");
        txtPassword.setPromptText("كلمة مرور قوية (8 أحرف على الأقل)");
        txtPhone.setPromptText("0660 xx xx xx");
        txtEmail.setPromptText("ahmed@electromeuble.dz");

        WizardStyles.addFormField(g, 0, 0, "اسم المستخدم للدخول *", txtUsername);
        WizardStyles.addFormField(g, 0, 1, "الاسم الكامل للموظف *", txtFullName);
        WizardStyles.addFormField(g, 1, 0, "كلمة المرور *", txtPassword);
        WizardStyles.addFormField(g, 1, 1, "رقم الهاتف", txtPhone);
        WizardStyles.addFormField(g, 2, 0, "البريد الإلكتروني (اختياري)", txtEmail);

        Label note = new Label("💡 ملاحظة: سيستخدم الموظف اسم المستخدم وكلمة المرور لتسجيل الدخول إلى النظام.");
        note.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #64748B; -fx-padding: 8 0;");

        v.getChildren().addAll(g, note);
        return v;
    }

    private VBox buildStep2() {
        VBox v = WizardStyles.createStepCard("2. الدور الوظيفي وصلاحيات ظهور الشاشات");

        // Role combo
        cbRole.getItems().addAll("CASHIER", "SELLER", "STOCK_MANAGER", "INSTALLMENT_SELLER", "MANAGER", "CUSTOM");
        cbRole.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(String object) {
                if (object == null) return "";
                return switch (object) {
                    case "CASHIER" -> "⚡ أمين صندوق (كاشير)";
                    case "SELLER" -> "🛋 بائع / موظف مبيعات";
                    case "STOCK_MANAGER" -> "📦 مسؤول المخزون والمستودعات";
                    case "INSTALLMENT_SELLER" -> "💳 مسؤول التقسيط والائتمان";
                    case "MANAGER" -> "👑 مدير المتجر (كامل الشاشات)";
                    case "CUSTOM" -> "⚙️ تخصيص يدوي للشاشات";
                    default -> object;
                };
            }
            @Override
            public String fromString(String string) { return string; }
        });
        cbRole.setStyle("-fx-font-size: 12.5px; -fx-pref-width: 280px;");

        HBox roleBox = new HBox(12);
        roleBox.setAlignment(Pos.CENTER_RIGHT);
        Label lblRole = new Label("الدور الوظيفي الرئيسي:");
        lblRole.setStyle("-fx-font-weight: bold; -fx-text-fill: #1E293B; -fx-font-size: 13px;");
        roleBox.getChildren().addAll(cbRole, lblRole);

        // Header for screens checklist
        HBox headerBox = new HBox(10);
        headerBox.setAlignment(Pos.CENTER_RIGHT);
        headerBox.setStyle("-fx-padding: 6 0 2 0;");

        Button btnSelectAll = new Button("✓ تحديد الكل");
        btnSelectAll.setStyle("-fx-background-color: #E0F2FE; -fx-text-fill: #0369A1; -fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 4 10; -fx-background-radius: 6; -fx-cursor: hand;");
        btnSelectAll.setOnAction(e -> setAllPermissions(true));

        Button btnDeselectAll = new Button("✗ إلغاء التحديد");
        btnDeselectAll.setStyle("-fx-background-color: #F1F5F9; -fx-text-fill: #64748B; -fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 4 10; -fx-background-radius: 6; -fx-cursor: hand;");
        btnDeselectAll.setOnAction(e -> setAllPermissions(false));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label lblPermsTitle = new Label("الشاشات المسموح بظهورها في القائمة الجانبية:");
        lblPermsTitle.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #334155;");

        headerBox.getChildren().addAll(btnDeselectAll, btnSelectAll, spacer, lblPermsTitle);

        // Build 3 category columns
        HBox columnsBox = new HBox(12);
        columnsBox.setAlignment(Pos.TOP_CENTER);

        VBox colSales = createCategoryColumn("🛒 المبيعات والعملاء", new String[][]{
                {"PAGE_POS", "⚡ نقطة البيع (الكاشير)"},
                {"PAGE_SALES", "🛍 المبيعات والفواتير"},
                {"PAGE_CUSTOMERS", "👥 بيانات وقائمة العملاء"},
                {"PAGE_CREDIT", "💳 عقود التقسيط والائتمان"},
                {"PAGE_DEBTS", "⚖ سجل الديون والمستحقات"}
        });

        VBox colStock = createCategoryColumn("📦 المخزون والمنتجات", new String[][]{
                {"PAGE_PRODUCTS", "🛋 المنتجات والكتالوج"},
                {"PAGE_INVENTORY", "📦 المخزون وحركات السلع"},
                {"PAGE_WAREHOUSES", "🏢 إدارة المستودعات"},
                {"PAGE_STOCK_COUNT", "📋 الجرد المخزني"},
                {"PAGE_PURCHASES", "🚚 المشتريات والموردين"}
        });

        VBox colAdmin = createCategoryColumn("⚙️ الإدارة والتقارير", new String[][]{
                {"PAGE_DASHBOARD", "🏠 لوحة التحكم الرئيسية"},
                {"PAGE_REPORTS", "📊 التقارير والإحصائيات"},
                {"PAGE_ZAKAT", "🪙 حاسبة الزكاة"},
                {"PAGE_USERS", "👤 الموظفين والصلاحيات"},
                {"PAGE_SETTINGS", "⚙ إعدادات النظام"}
        });

        HBox.setHgrow(colSales, Priority.ALWAYS);
        HBox.setHgrow(colStock, Priority.ALWAYS);
        HBox.setHgrow(colAdmin, Priority.ALWAYS);
        columnsBox.getChildren().addAll(colSales, colStock, colAdmin);

        ScrollPane scroll = new ScrollPane(columnsBox);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent; -fx-border-color: transparent;");
        scroll.setPrefViewportHeight(280);

        // Listen for role changes to auto-select presets
        cbRole.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !updatingPreset) {
                applyRolePreset(newVal);
            }
        });
        cbRole.setValue("CASHIER");

        Label hint = new Label("💡 يمكنك تخصيص أي شاشة بالنقر المباشر على مربع الاختيار التابع لها دون التقيد بالدور.");
        hint.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");

        v.getChildren().addAll(roleBox, new Separator(), headerBox, scroll, hint);
        return v;
    }

    private VBox createCategoryColumn(String title, String[][] items) {
        VBox box = new VBox(8);
        box.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 10 12;");

        Label lbl = new Label(title);
        lbl.setStyle("-fx-font-weight: bold; -fx-font-size: 12.5px; -fx-text-fill: #1E293B; -fx-padding: 0 0 4 0;");
        box.getChildren().add(lbl);
        box.getChildren().add(new Separator());

        for (String[] item : items) {
            String code = item[0];
            String label = item[1];
            CheckBox chk = new CheckBox(label);
            chk.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #334155; -fx-cursor: hand;");
            chk.setWrapText(true);
            pageCheckBoxes.put(code, chk);
            box.getChildren().add(chk);
        }

        return box;
    }

    private void applyRolePreset(String role) {
        updatingPreset = true;
        try {
            Set<String> allowed = switch (role) {
                case "CASHIER" -> Set.of("PAGE_POS", "PAGE_SALES", "PAGE_CUSTOMERS");
                case "SELLER" -> Set.of("PAGE_POS", "PAGE_SALES", "PAGE_CUSTOMERS", "PAGE_PRODUCTS");
                case "STOCK_MANAGER" -> Set.of("PAGE_PRODUCTS", "PAGE_INVENTORY", "PAGE_WAREHOUSES", "PAGE_STOCK_COUNT", "PAGE_PURCHASES");
                case "INSTALLMENT_SELLER" -> Set.of("PAGE_CREDIT", "PAGE_CUSTOMERS", "PAGE_POS", "PAGE_SALES", "PAGE_PRODUCTS", "PAGE_DEBTS");
                case "MANAGER" -> Set.of("PAGE_DASHBOARD", "PAGE_POS", "PAGE_PRODUCTS", "PAGE_INVENTORY", "PAGE_WAREHOUSES",
                        "PAGE_STOCK_COUNT", "PAGE_CUSTOMERS", "PAGE_SALES", "PAGE_PURCHASES", "PAGE_CREDIT", "PAGE_REPORTS",
                        "PAGE_DEBTS", "PAGE_ZAKAT", "PAGE_USERS", "PAGE_SETTINGS");
                default -> Collections.emptySet();
            };

            if (!"CUSTOM".equals(role)) {
                for (Map.Entry<String, CheckBox> e : pageCheckBoxes.entrySet()) {
                    e.getValue().setSelected(allowed.contains(e.getKey()));
                }
            }
        } finally {
            updatingPreset = false;
        }
    }

    private void setAllPermissions(boolean select) {
        updatingPreset = true;
        try {
            for (CheckBox chk : pageCheckBoxes.values()) {
                chk.setSelected(select);
            }
        } finally {
            updatingPreset = false;
        }
    }

    @Override
    protected boolean validateCurrentStep() {
        if (currentStep == 1) {
            if (txtUsername.getText().trim().isEmpty()) {
                showError("اسم المستخدم مطلوب للدخول إلى النظام");
                return false;
            }
            if (txtFullName.getText().trim().isEmpty()) {
                showError("الاسم الكامل للمستخدم مطلوب");
                return false;
            }
            if (txtPassword.getText().length() < 8) {
                showError("كلمة المرور يجب أن تكون 8 أحرف على الأقل");
                return false;
            }
        } else if (currentStep == 2) {
            boolean anySelected = pageCheckBoxes.values().stream().anyMatch(CheckBox::isSelected);
            if (!anySelected) {
                showError("يرجى اختيار شاشة واحدة على الأقل للمستخدم");
                return false;
            }
        }
        return true;
    }

    @Override
    protected void onFinish() {
        Map<String, Object> map = new HashMap<>();
        map.put("username", txtUsername.getText().trim());
        map.put("fullName", txtFullName.getText().trim());
        map.put("password", txtPassword.getText());
        map.put("phone", txtPhone.getText().trim());
        map.put("email", txtEmail.getText().trim());

        String selectedRole = cbRole.getValue();
        if (selectedRole == null || "CUSTOM".equals(selectedRole)) {
            selectedRole = "SELLER";
        }
        map.put("roles", List.of(selectedRole));

        List<String> perms = new ArrayList<>();
        for (Map.Entry<String, CheckBox> e : pageCheckBoxes.entrySet()) {
            if (e.getValue().isSelected()) {
                perms.add(e.getKey());
            }
        }
        map.put("permissions", perms);

        ApiClient.getInstance().postAsync("/api/v1/users", map, JsonNode.class)
                .thenAccept(res -> Platform.runLater(() -> {
                    if (onCreated != null) onCreated.accept(null);
                    stage.close();
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> showError("فشل إنشاء المستخدم: " + ex.getMessage()));
                    return null;
                });
    }

    private void showError(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        ThemeManager.styleDialog(a);
        a.showAndWait();
    }
}
