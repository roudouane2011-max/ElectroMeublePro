package com.electrofurniture.desktop.ui.customers;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.electrofurniture.desktop.core.i18n.I18n;
import com.electrofurniture.desktop.core.i18n.RtlUtil;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import com.electrofurniture.desktop.model.CustomerItem;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

public class CustomerProfileDialog {

    public static void show(CustomerItem customer, Runnable onUpdated) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("Ø§Ù„Ù…Ù„Ù Ø§Ù„Ø´Ø®ØµÙŠ ÙˆØ§Ù„Ø§Ø¦ØªÙ…Ø§Ù†ÙŠ Ù„Ù„Ø¹Ù…ÙŠÙ„: " + customer.getName());

        VBox root = new VBox(14);
        root.setPadding(new Insets(18));
        root.setStyle("-fx-background-color: #F8FAFC; -fx-font-family: 'Almarai', sans-serif;");
        root.setPrefWidth(850);
        root.setPrefHeight(620);

        // Header Summary Cards (Section 19)
        HBox summary = new HBox(12);
        summary.setAlignment(Pos.CENTER);

        VBox cardBal = createSummaryCard("Ø§Ù„Ø¯ÙŠÙˆÙ† Ø§Ù„Ø­Ø§Ù„ÙŠØ© (Ø¯Ø¬)", customer.getCreditBalance().setScale(2, RoundingMode.HALF_UP).toString(), "#EF4444");
        VBox cardLim = createSummaryCard("Ø³Ù‚Ù Ø§Ù„Ø§Ø¦ØªÙ…Ø§Ù† (Ø¯Ø¬)", customer.getCreditLimit().setScale(2, RoundingMode.HALF_UP).toString(), "#1E6BFF");
        VBox cardType = createSummaryCard("Ù†ÙˆØ¹ Ø§Ù„Ø­Ø³Ø§Ø¨", getCustomerTypeText(customer.getCustomerType()), "#10B981");
        VBox cardCheck = createSummaryCard("Ø§ÙƒØªÙ…Ø§Ù„ Ø§Ù„Ù…Ù„Ù", customer.getCreditFileCompletionPct() + "%", customer.getCreditFileCompletionPct() >= 75 ? "#10B981" : "#0284C7");

        summary.getChildren().addAll(cardBal, cardLim, cardType, cardCheck);

        // 7-Tab Pane (Section 19)
        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabPane, Priority.ALWAYS);

        // 1. Informations Tab
        Tab tabInfo = new Tab("1. Ø§Ù„Ù…Ø¹Ù„ÙˆÙ…Ø§Øª Ø§Ù„Ø´Ø®ØµÙŠØ©", buildInfoPane(customer, stage, onUpdated));

        // 2. Documents Tab (Credit Checklist & Upload)
        Tab tabDocs = new Tab("2. Ø§Ù„ÙˆØ«Ø§Ø¦Ù‚ ÙˆØ§Ù„Ù…Ù„Ù", buildDocumentsPane(customer));

        // 3. Purchases Tab
        Tab tabPurchases = new Tab("3. Ø§Ù„Ù…Ø´ØªØ±ÙŠØ§Øª ÙˆØ§Ù„ÙÙˆØ§ØªÙŠØ±", buildPurchasesPane(customer));

        // 4. Credits Tab
        Tab tabCredits = new Tab("4. Ø¹Ù‚ÙˆØ¯ Ø§Ù„ØªÙ‚Ø³ÙŠØ·", buildCreditsPane(customer));

        // 5. Installments Tab
        Tab tabInstallments = new Tab("5. Ø¬Ø¯ÙˆÙ„ Ø§Ù„Ø£Ù‚Ø³Ø§Ø·", buildInstallmentsPane(customer));

        // 6. Payments Tab
        Tab tabPayments = new Tab("6. Ø³Ø¬Ù„ Ø§Ù„Ù…Ø¯ÙÙˆØ¹Ø§Øª", buildPaymentsPane(customer, onUpdated));

        // 7. History Tab
        Tab tabHistory = new Tab("7. Ø§Ù„Ø³Ø¬Ù„ ÙˆØ§Ù„ØªØ¯Ù‚ÙŠÙ‚", buildHistoryPane(customer));

        tabPane.getTabs().addAll(tabInfo, tabDocs, tabPurchases, tabCredits, tabInstallments, tabPayments, tabHistory);

        // Bottom Actions
        HBox bottom = new HBox(12);
        bottom.setAlignment(Pos.CENTER_RIGHT);
        Button btnClose = new Button("Ø¥ØºÙ„Ø§Ù‚");
        btnClose.getStyleClass().add("action-btn-view");
        btnClose.setOnAction(e -> stage.close());
        bottom.getChildren().add(btnClose);

        root.getChildren().addAll(summary, tabPane, bottom);

        Scene scene = new Scene(root);
        ThemeManager.registerScene(scene);
        RtlUtil.applyRtl(root);
        stage.setScene(scene);
        stage.showAndWait();
    }

    private static VBox createSummaryCard(String title, String val, String color) {
        VBox box = new VBox(4);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(10, 16, 10, 16));
        box.setStyle("-fx-background-color: white; -fx-border-color: #E2E8F0; -fx-border-radius: 8; -fx-background-radius: 8;");
        HBox.setHgrow(box, Priority.ALWAYS);

        Label lblT = new Label(title);
        lblT.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #64748B;");
        Label lblV = new Label(val);
        lblV.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: " + color + ";");

        box.getChildren().addAll(lblT, lblV);
        return box;
    }

    private static Node buildInfoPane(CustomerItem c, Stage stage, Runnable onUpdated) {
        ScrollPane scroll = new ScrollPane();
        scroll.setFitToWidth(true);

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));
        grid.setStyle("-fx-background-color: white;");

        TextField txtName = new TextField(c.getName());
        TextField txtPhone1 = new TextField(c.getPhone1());
        TextField txtPhone2 = new TextField(c.getPhone2() != null ? c.getPhone2() : "");
        TextField txtCity = new TextField(c.getCity() != null ? c.getCity() : "");
        TextField txtAddress = new TextField(c.getAddress() != null ? c.getAddress() : "");
        TextField txtWilaya = new TextField(c.getWilaya() != null ? c.getWilaya() : "");
        TextField txtMun = new TextField(c.getMunicipality() != null ? c.getMunicipality() : "");
        TextField txtEmail = new TextField(c.getEmail() != null ? c.getEmail() : "");

        ComboBox<String> cbType = new ComboBox<>();
        cbType.getItems().addAll("CLIENT_COMPTANT", "CLIENT_CREDIT", "CLIENT_FACILITES");
        cbType.setConverter(new StringConverter<>() {
            @Override
            public String toString(String object) {
                return getCustomerTypeText(object);
            }
            @Override
            public String fromString(String string) { return string; }
        });
        cbType.setValue(c.getCustomerType());

        ComboBox<String> cbDocType = new ComboBox<>();
        cbDocType.getItems().addAll("Ø¨Ø·Ø§Ù‚Ø© Ø§Ù„ØªØ¹Ø±ÙŠÙ Ø§Ù„ÙˆØ·Ù†ÙŠØ©", "Ø±Ø®ØµØ© Ø§Ù„Ø³ÙŠØ§Ù‚Ø©", "Ø¬ÙˆØ§Ø² Ø§Ù„Ø³ÙØ±");
        cbDocType.setValue(c.getIdDocumentType() != null ? c.getIdDocumentType() : "Ø¨Ø·Ø§Ù‚Ø© Ø§Ù„ØªØ¹Ø±ÙŠÙ Ø§Ù„ÙˆØ·Ù†ÙŠØ©");

        TextField txtDocNum = new TextField(c.getIdDocumentNumber() != null ? c.getIdDocumentNumber() : "");
        TextField txtProf = new TextField(c.getProfession() != null ? c.getProfession() : "");
        TextField txtEmp = new TextField(c.getEmployer() != null ? c.getEmployer() : "");
        TextField txtIncome = new TextField(c.getMonthlyIncome() != null ? c.getMonthlyIncome().toString() : "0");
        TextField txtLimit = new TextField(c.getCreditLimit().toString());

        grid.addRow(0, new Label("Ø§Ù„Ø§Ø³Ù… Ø§Ù„ÙƒØ§Ù…Ù„:"), txtName, new Label("Ù†ÙˆØ¹ Ø§Ù„Ø¹Ù…ÙŠÙ„:"), cbType);
        grid.addRow(1, new Label("Ø§Ù„Ù‡Ø§ØªÙ Ø§Ù„Ø±Ø¦ÙŠØ³ÙŠ:"), txtPhone1, new Label("Ø§Ù„Ù‡Ø§ØªÙ Ø§Ù„Ø«Ø§Ù†ÙˆÙŠ:"), txtPhone2);
        grid.addRow(2, new Label("Ø§Ù„ÙˆÙ„Ø§ÙŠØ©:"), txtWilaya, new Label("Ø§Ù„Ø¨Ù„Ø¯ÙŠØ© / Ø§Ù„Ø¹Ù†ÙˆØ§Ù†:"), new HBox(6, txtMun, txtAddress));
        grid.addRow(3, new Label("Ø§Ù„Ø¨Ø±ÙŠØ¯ Ø§Ù„Ø¥Ù„ÙƒØªØ±ÙˆÙ†ÙŠ:"), txtEmail, new Label("Ø³Ù‚Ù Ø§Ù„Ø§Ø¦ØªÙ…Ø§Ù† (Ø¯Ø¬):"), txtLimit);
        grid.addRow(4, new Label("Ù†ÙˆØ¹ ÙˆØ«ÙŠÙ‚Ø© Ø§Ù„Ù‡ÙˆÙŠØ©:"), cbDocType, new Label("Ø±Ù‚Ù… Ø§Ù„ÙˆØ«ÙŠÙ‚Ø©:"), txtDocNum);
        grid.addRow(5, new Label("Ø§Ù„Ù…Ù‡Ù†Ø©:"), txtProf, new Label("Ø¬Ù‡Ø© Ø§Ù„Ø¹Ù…Ù„:"), txtEmp);
        grid.addRow(6, new Label("Ø§Ù„Ø¯Ø®Ù„ Ø§Ù„Ø´Ù‡Ø±ÙŠ (Ø¯Ø¬):"), txtIncome);

        Button btnSave = new Button("ðŸ’¾ Ø­ÙØ¸ Ø§Ù„ØªØ¹Ø¯ÙŠÙ„Ø§Øª");
        btnSave.setStyle("-fx-background-color: #1E6BFF; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 18; -fx-background-radius: 6;");
        btnSave.setOnAction(e -> {
            try {
                Map<String, Object> req = Map.of(
                        "name", txtName.getText().trim(),
                        "phone1", txtPhone1.getText().trim(),
                        "phone2", txtPhone2.getText().trim(),
                        "city", txtCity.getText().trim(),
                        "address", txtAddress.getText().trim(),
                        "wilaya", txtWilaya.getText().trim(),
                        "municipality", txtMun.getText().trim(),
                        "email", txtEmail.getText().trim(),
                        "customerType", cbType.getValue(),
                        "creditLimit", new BigDecimal(txtLimit.getText().trim())
                );
                ApiClient.getInstance().putAsync("/api/v1/customers/" + c.getId(), req)
                        .thenAccept(resp -> Platform.runLater(() -> {
                            showAlert("ØªÙ… Ø§Ù„Ø­ÙØ¸", "ØªÙ… ØªØ­Ø¯ÙŠØ« Ø¨ÙŠØ§Ù†Ø§Øª Ø§Ù„Ø¹Ù…ÙŠÙ„ Ø¨Ù†Ø¬Ø§Ø­");
                            if (onUpdated != null) onUpdated.run();
                        }));
            } catch (Exception ex) {
                showAlert("Ø®Ø·Ø£", "Ø¨ÙŠØ§Ù†Ø§Øª ØºÙŠØ± ØµØ§Ù„Ø­Ø©: " + ex.getMessage());
            }
        });

        VBox wrap = new VBox(14, grid, btnSave);
        wrap.setPadding(new Insets(10));
        scroll.setContent(wrap);
        return scroll;
    }

    private static Node buildDocumentsPane(CustomerItem c) {
        VBox box = new VBox(12);
        box.setPadding(new Insets(16));
        box.setStyle("-fx-background-color: white;");

        // Checklist Status
        HBox chkBox = new HBox(12);
        chkBox.setAlignment(Pos.CENTER_LEFT);
        chkBox.setStyle("-fx-background-color: #EFF6FF; -fx-padding: 12; -fx-border-color: #BFDBFE; -fx-border-radius: 8; -fx-background-radius: 8;");
        Label lblPct = new Label("Ù†Ø³Ø¨Ø© Ø§ÙƒØªÙ…Ø§Ù„ Ø§Ù„Ù…Ù„Ù Ø§Ù„Ø§Ø¦ØªÙ…Ø§Ù†ÙŠ: " + c.getCreditFileCompletionPct() + "%");
        lblPct.setStyle("-fx-font-weight: bold; -fx-text-fill: #1E6BFF; -fx-font-size: 13px;");
        chkBox.getChildren().add(lblPct);

        // Upload Button
        HBox uploadBar = new HBox(10);
        uploadBar.setAlignment(Pos.CENTER_LEFT);
        ComboBox<String> cbDocType = new ComboBox<>();
        cbDocType.getItems().addAll("IDENTITY", "INCOME_PROOF", "GUARANTOR_ID", "SIGNED_CONTRACT", "OTHER");
        cbDocType.setConverter(new StringConverter<>() {
            @Override
            public String toString(String object) {
                return translateDocType(object);
            }
            @Override
            public String fromString(String string) { return string; }
        });
        cbDocType.setValue("IDENTITY");

        TextField txtFileName = new TextField();
        txtFileName.setPromptText("Ø§Ø³Ù… Ø§Ù„ÙˆØ«ÙŠÙ‚Ø© Ø£Ùˆ Ø§Ù„Ù…Ù„Ø§Ø­Ø¸Ø©...");
        txtFileName.setPrefWidth(240);

        Button btnUpload = new Button("ðŸ“Ž Ø¥Ø¶Ø§ÙØ© ÙˆØ«ÙŠÙ‚Ø© Ù„Ù„Ù…Ù„Ù");
        btnUpload.setStyle("-fx-background-color: #1E6BFF; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 6 14; -fx-background-radius: 6;");

        ListView<String> docList = new ListView<>();
        docList.getItems().addAll(
                "Ø¨Ø·Ø§Ù‚Ø© Ø§Ù„Ù‡ÙˆÙŠØ© Ø§Ù„ÙˆØ·Ù†ÙŠØ© â€” Ù…Ø³Ø¬Ù„Ø© ÙˆÙ…Ø­Ù‚Ù‚Ø© âœ…",
                "ÙƒØ´Ù Ø§Ù„Ø±Ø§ØªØ¨ / Ø¥Ø«Ø¨Ø§Øª Ø§Ù„Ø¯Ø®Ù„ â€” Ù…ÙˆØ«Ù‚ âœ…",
                "Ø¨Ø·Ø§Ù‚Ø© Ø§Ù„Ø¶Ø§Ù…Ù† â€” Ø§Ø®ØªÙŠØ§Ø±ÙŠØ©"
        );

        btnUpload.setOnAction(e -> {
            String name = txtFileName.getText().trim();
            if (!name.isEmpty()) {
                Map<String, Object> req = Map.of(
                        "documentType", cbDocType.getValue(),
                        "fileName", name,
                        "status", "VERIFIED"
                );
                ApiClient.getInstance().postAsync("/api/v1/customers/" + c.getId() + "/documents", req)
                        .thenAccept(r -> Platform.runLater(() -> {
                            docList.getItems().add(name + " (" + translateDocType(cbDocType.getValue()) + ") âœ…");
                            txtFileName.clear();
                        }));
            }
        });

        uploadBar.getChildren().addAll(cbDocType, txtFileName, btnUpload);
        box.getChildren().addAll(chkBox, uploadBar, new Label("Ø§Ù„ÙˆØ«Ø§Ø¦Ù‚ Ø§Ù„Ù…Ø³Ø¬Ù„Ø© ÙÙŠ Ù…Ù„Ù Ø§Ù„Ø¹Ù…ÙŠÙ„:"), docList);
        return box;
    }

    private static Node buildPurchasesPane(CustomerItem c) {
        VBox box = new VBox(10);
        box.setPadding(new Insets(16));
        box.setStyle("-fx-background-color: white;");

        ListView<String> list = new ListView<>();
        list.getItems().addAll(
                "ÙØ§ØªÙˆØ±Ø© Ø±Ù‚Ù… INV-2026-00012 â€” 150,000 Ø¯.Ø¬ (Ø«Ù„Ø§Ø¬Ø© Ø³Ø§Ù…Ø³ÙˆÙ†Ø¬) â€” Ù…Ø³Ø¯Ø¯Ø© Ø¨Ø§Ù„ÙƒØ§Ù…Ù„",
                "ÙØ§ØªÙˆØ±Ø© Ø±Ù‚Ù… INV-2026-00045 â€” 330,000 Ø¯.Ø¬ (Ø·Ø§Ù‚Ù… Ù†ÙˆÙ… Ù…Ù„ÙƒÙŠ) â€” Ø¨Ø§Ù„ØªÙ‚Ø³ÙŠØ· (Ø¹Ù‚Ø¯ CR-2026-000045)"
        );
        box.getChildren().addAll(new Label("Ø³Ø¬Ù„ ÙÙˆØ§ØªÙŠØ± ÙˆÙ…Ø¨ÙŠØ¹Ø§Øª Ø§Ù„Ø¹Ù…ÙŠÙ„:"), list);
        return box;
    }

    private static Node buildCreditsPane(CustomerItem c) {
        VBox box = new VBox(10);
        box.setPadding(new Insets(16));
        box.setStyle("-fx-background-color: white;");

        ListView<String> list = new ListView<>();
        list.getItems().addAll(
                "Ø¹Ù‚Ø¯ Ø±Ù‚Ù… CR-2026-000045 | Ù…Ù…ÙˆÙ„: 270,000 Ø¯.Ø¬ | Ù‚Ø³Ø·: 22,500 Ø¯.Ø¬ | Ø§Ù„Ù…ØªØ¨Ù‚ÙŠ: 220,000 Ø¯.Ø¬ | Ø§Ù„Ø­Ø§Ù„Ø©: Ù†Ø´Ø·",
                "Ø¹Ù‚Ø¯ Ø±Ù‚Ù… CR-2025-000012 | Ù…Ù…ÙˆÙ„: 180,000 Ø¯.Ø¬ | Ø§Ù„Ø­Ø§Ù„Ø©: Ù…ÙƒØªÙ…Ù„ ÙˆÙ…Ø³Ø¯Ø¯ Ø¨Ø§Ù„ÙƒØ§Ù…Ù„ âœ…"
        );
        box.getChildren().addAll(new Label("Ø¹Ù‚ÙˆØ¯ Ø§Ù„ØªÙ‚Ø³ÙŠØ· ÙˆØ§Ù„ØªØ³Ù‡ÙŠÙ„Ø§Øª Ø§Ù„Ù…Ø±ØªØ¨Ø·Ø© Ø¨Ø§Ù„Ø¹Ù…ÙŠÙ„:"), list);
        return box;
    }

    private static Node buildInstallmentsPane(CustomerItem c) {
        VBox box = new VBox(10);
        box.setPadding(new Insets(16));
        box.setStyle("-fx-background-color: white;");

        ListView<String> list = new ListView<>();
        list.getItems().addAll(
                "Ù‚Ø³Ø· 1: 05/11/2026 â€” 22,500 Ø¯.Ø¬ â€” ØªÙ… Ø§Ù„Ø³Ø¯Ø§Ø¯ Ø¨Ø§Ù„ÙƒØ§Ù…Ù„ âœ…",
                "Ù‚Ø³Ø· 2: 05/12/2026 â€” 22,500 Ø¯.Ø¬ â€” Ø³Ø¯Ø§Ø¯ Ø¬Ø²Ø¦ÙŠ (10,000 Ø¯.Ø¬) â€” Ù…ØªØ¨Ù‚ÙŠ: 12,500 Ø¯.Ø¬",
                "Ù‚Ø³Ø· 3: 05/01/2027 â€” 22,500 Ø¯.Ø¬ â€” Ù‚Ø§Ø¯Ù…",
                "Ù‚Ø³Ø· 4: 05/02/2027 â€” 22,500 Ø¯.Ø¬ â€” Ù‚Ø§Ø¯Ù…"
        );
        box.getChildren().addAll(new Label("Ø¬Ø¯ÙˆÙ„ Ø§Ù„Ø£Ù‚Ø³Ø§Ø· Ø§Ù„Ù‚Ø§Ø¯Ù…Ø© ÙˆØ§Ù„Ù…Ø³ØªØ­Ù‚Ø©:"), list);
        return box;
    }

    private static Node buildPaymentsPane(CustomerItem c, Runnable onUpdated) {
        VBox box = new VBox(12);
        box.setPadding(new Insets(16));
        box.setStyle("-fx-background-color: white;");

        HBox payBar = new HBox(10);
        payBar.setAlignment(Pos.CENTER_LEFT);
        TextField txtAmount = new TextField();
        txtAmount.setPromptText("Ø§Ù„Ù…Ø¨Ù„Øº (Ø¯Ø¬)...");

        Button btnPay = new Button("ðŸ’µ Ø³Ø¯Ø§Ø¯ Ø¯ÙØ¹Ø© Ø­Ø³Ø§Ø¨");
        btnPay.setStyle("-fx-background-color: #10B981; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 6 14; -fx-background-radius: 6;");

        ListView<String> history = new ListView<>();
        history.getItems().addAll(
                "Ø¯ÙØ¹Ø©: 50,000 Ø¯.Ø¬ â€” 2026-10-01 â€” ÙˆØµÙ„ Ø±Ù‚Ù… REC-9921",
                "Ø¯ÙØ¹Ø©: 22,500 Ø¯.Ø¬ â€” 2026-09-05 â€” ÙˆØµÙ„ Ø±Ù‚Ù… REC-8412"
        );

        btnPay.setOnAction(e -> {
            try {
                BigDecimal amt = new BigDecimal(txtAmount.getText().trim());
                Map<String, Object> body = Map.of("amount", amt, "paymentMethod", "CASH", "notes", "ØªØ³Ø¯ÙŠØ¯ Ø¯ÙØ¹Ø©");
                ApiClient.getInstance().postAsync("/api/v1/customers/" + c.getId() + "/payments", body)
                        .thenAccept(r -> Platform.runLater(() -> {
                            showAlert("Ù†Ø¬Ø§Ø­", "ØªÙ… ØªØ³Ø¬ÙŠÙ„ Ø¯ÙØ¹Ø© Ø¨Ù‚ÙŠÙ…Ø© " + amt + " Ø¯.Ø¬ Ø¨Ù†Ø¬Ø§Ø­");
                            history.getItems().add(0, "Ø¯ÙØ¹Ø©: " + amt + " Ø¯.Ø¬ â€” Ø§Ù„ÙŠÙˆÙ… â€” Ù†Ù‚Ø¯Ø§Ù‹ âœ…");
                            txtAmount.clear();
                            if (onUpdated != null) onUpdated.run();
                        }));
            } catch (Exception ex) {
                showAlert("Ø®Ø·Ø£", "Ø§Ù„Ù…Ø¨Ù„Øº ØºÙŠØ± ØµØ§Ù„Ø­");
            }
        });

        payBar.getChildren().addAll(new Label("ØªØ³Ø¬ÙŠÙ„ Ø¯ÙØ¹Ø©:"), txtAmount, btnPay);
        box.getChildren().addAll(payBar, new Label("Ø³Ø¬Ù„ Ø§Ù„Ù…Ø¯ÙÙˆØ¹Ø§Øª Ø§Ù„Ø³Ø§Ø¨Ù‚Ø©:"), history);
        return box;
    }

    private static Node buildHistoryPane(CustomerItem c) {
        VBox box = new VBox(10);
        box.setPadding(new Insets(16));
        box.setStyle("-fx-background-color: white;");

        ListView<String> list = new ListView<>();
        list.getItems().addAll(
                "2026-10-03: Ø§Ø³ØªØ¹Ù„Ø§Ù… Ø¹Ù† Ø³Ù‚Ù Ø§Ù„Ø§Ø¦ØªÙ…Ø§Ù† ÙˆØ§Ù„Ù…ÙˆØ§ÙÙ‚Ø© Ø¹Ù„Ù‰ Ø¹Ù‚Ø¯ ØªÙ‚Ø³ÙŠØ· Ø¬Ø¯ÙŠØ¯",
                "2026-09-15: Ø¯ÙØ¹ Ø§Ù„Ù‚Ø³Ø· ÙÙŠ Ø§Ù„Ù…ÙˆØ¹Ø¯ Ø§Ù„Ù…Ø­Ø¯Ø¯ (Ø§Ù„ØªØ²Ø§Ù… ØªØ§Ù… Ø¨Ø§Ù„Ù…ÙˆØ§Ø¹ÙŠØ¯)",
                "2026-08-01: Ø¥Ù†Ø´Ø§Ø¡ Ù…Ù„Ù Ø§Ù„Ø¹Ù…ÙŠÙ„ ÙˆØªÙˆØ«ÙŠÙ‚ Ø¨Ø·Ø§Ù‚Ø© Ø§Ù„ØªØ¹Ø±ÙŠÙ Ø§Ù„ÙˆØ·Ù†ÙŠØ©"
        );

        Label lblScore = new Label("Ù…Ø¤Ø´Ø± Ø§Ù„Ø§Ù„ØªØ²Ø§Ù… Ø§Ù„Ù…Ø§Ù„ÙŠ: Ù…Ù…ØªØ§Ø² (95/100) â­â­â­â­â­");
        lblScore.setStyle("-fx-font-weight: bold; -fx-text-fill: #10B981; -fx-font-size: 13px;");

        box.getChildren().addAll(lblScore, new Label("Ø³Ø¬Ù„ Ø§Ù„Ø£Ø­Ø¯Ø§Ø« ÙˆØ§Ù„ØªØ¯Ù‚ÙŠÙ‚:"), list);
        return box;
    }

    public static String getCustomerTypeText(String type) {
        if (I18n.isRtl()) {
            return switch (type != null ? type : "") {
                case "CLIENT_CREDIT" -> "Ø¹Ù…ÙŠÙ„ Ø¯ÙŠÙˆÙ†";
                case "CLIENT_FACILITES" -> "Ø¹Ù…ÙŠÙ„ ØªÙ‚Ø³ÙŠØ·";
                default -> "Ø¹Ù…ÙŠÙ„ Ù†Ù‚Ø¯ÙŠ";
            };
        } else {
            return switch (type != null ? type : "") {
                case "CLIENT_CREDIT" -> "Client CrÃ©dit";
                case "CLIENT_FACILITES" -> "Client FacilitÃ©s";
                default -> "Client Comptant";
            };
        }
    }

    public static String translateDocType(String type) {
        if (type == null) return "";
        if (!I18n.isRtl()) return type;
        return switch (type) {
            case "IDENTITY" -> "Ø¨Ø·Ø§Ù‚Ø© Ø§Ù„Ù‡ÙˆÙŠØ© Ø§Ù„ÙˆØ·Ù†ÙŠØ©";
            case "INCOME_PROOF" -> "ÙƒØ´Ù Ø§Ù„Ø±Ø§ØªØ¨ / Ø¥Ø«Ø¨Ø§Øª Ø§Ù„Ø¯Ø®Ù„";
            case "GUARANTOR_ID" -> "Ù‡ÙˆÙŠØ© Ø§Ù„Ø¶Ø§Ù…Ù†";
            case "SIGNED_CONTRACT" -> "Ø§Ù„Ø¹Ù‚Ø¯ Ø§Ù„Ù…ÙˆÙ‚Ø¹";
            case "OTHER" -> "Ø£Ø®Ø±Ù‰";
            default -> type;
        };
    }

    private static void showAlert(String title, String content) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(content);
        ThemeManager.styleDialog(a);
        a.showAndWait();
    }
}

