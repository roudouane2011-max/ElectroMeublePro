package com.electrofurniture.desktop.ui.credit;

import com.electrofurniture.desktop.core.i18n.I18n;
import com.electrofurniture.desktop.core.i18n.RtlUtil;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import com.electrofurniture.desktop.model.CreditContractItem;
import com.electrofurniture.desktop.model.InstallmentItem;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.PrinterJob;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class CreditDocumentPrintHelper {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public static void showPaymentReceipt(CreditContractItem contract, BigDecimal amount, String method, String receiptNo) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("ÙˆØµÙ„ Ø§Ø³ØªÙ„Ø§Ù… Ø¯ÙØ¹Ø© ØªÙ‚Ø³ÙŠØ·");

        VBox doc = new VBox(12);
        doc.setPadding(new Insets(24));
        doc.setStyle("-fx-background-color: white; -fx-font-family: 'Almarai', sans-serif;");
        doc.setPrefWidth(420);

        // Header
        VBox header = new VBox(4);
        header.setAlignment(Pos.CENTER);
        Label title = new Label("Ø¨ÙŠØªÙƒÙ… Ù„Ù„Ø£Ø«Ø§Ø« ÙˆØ§Ù„Ø£Ø¬Ù‡Ø²Ø© Ø§Ù„ÙƒÙ‡Ø±ÙˆÙ…Ù†Ø²Ù„ÙŠØ©");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        Label sub = new Label("ÙˆØµÙ„ Ø§Ø³ØªÙ„Ø§Ù… Ø¯ÙØ¹Ø© ØªÙ‚Ø³ÙŠØ·");
        sub.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B;");
        header.getChildren().addAll(title, sub, new Separator());

        // Details
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);

        grid.addRow(0, new Label("Ø±Ù‚Ù… Ø§Ù„ÙˆØµÙ„:"), new Label(receiptNo != null ? receiptNo : "RCP-" + System.currentTimeMillis() % 100000));
        grid.addRow(1, new Label("Ø±Ù‚Ù… Ø§Ù„Ø¹Ù‚Ø¯:"), new Label(contract.getContractNumber()));
        grid.addRow(2, new Label("Ø§Ù„Ø¹Ù…ÙŠÙ„:"), new Label(contract.getCustomerName() + " (" + contract.getCustomerPhone() + ")"));
        grid.addRow(3, new Label("ØªØ§Ø±ÙŠØ® Ø§Ù„Ø¯ÙØ¹:"), new Label(LocalDate.now().format(DATE_FMT)));
        grid.addRow(4, new Label("Ø·Ø±ÙŠÙ‚Ø© Ø§Ù„Ø¯ÙØ¹:"), new Label(translateMethod(method)));

        Label lblAmount = new Label(amount + " Ø¯.Ø¬");
        lblAmount.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #10B981;");
        grid.addRow(5, new Label("Ø§Ù„Ù…Ø¨Ù„Øº Ø§Ù„Ù…Ø¯ÙÙˆØ¹:"), lblAmount);

        Label lblRemain = new Label(contract.getRemainingBalance() + " Ø¯.Ø¬");
        lblRemain.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #EF4444;");
        grid.addRow(6, new Label("Ø§Ù„Ø±ØµÙŠØ¯ Ø§Ù„Ù…ØªØ¨Ù‚ÙŠ:"), lblRemain);

        // Signatures
        HBox sigBox = new HBox(40);
        sigBox.setAlignment(Pos.CENTER);
        sigBox.setPadding(new Insets(20, 0, 10, 0));
        VBox sigCustomer = new VBox(25, new Label("ØªÙˆÙ‚ÙŠØ¹ Ø§Ù„Ø¹Ù…ÙŠÙ„:"), new Label("_________________"));
        VBox sigCashier = new VBox(25, new Label("Ø®ØªÙ… ÙˆØªÙˆÙ‚ÙŠØ¹ Ø§Ù„Ù…Ø­Ù„:"), new Label("_________________"));
        sigBox.getChildren().addAll(sigCashier, sigCustomer);

        // Actions
        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER);
        Button btnPrint = new Button("ðŸ–¨ Ø·Ø¨Ø§Ø¹Ø© Ø§Ù„ÙˆØµÙ„");
        btnPrint.getStyleClass().add("btn-primary-solid");
        btnPrint.setStyle("-fx-background-color: #1E6BFF; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 6;");
        btnPrint.setOnAction(e -> executePrint(stage, doc));

        Button btnClose = new Button("Ø¥ØºÙ„Ø§Ù‚");
        btnClose.getStyleClass().add("action-btn-view");
        btnClose.setOnAction(e -> stage.close());
        actions.getChildren().addAll(btnPrint, btnClose);

        doc.getChildren().addAll(header, grid, new Separator(), sigBox, new Separator(), actions);

        Scene scene = new Scene(new ScrollPane(doc), 460, 500);
        ThemeManager.registerScene(scene);
        RtlUtil.applyRtl(doc);
        stage.setScene(scene);
        stage.showAndWait();
    }

    public static void showInstallmentSchedule(CreditContractItem contract) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("Ø¬Ø¯ÙˆÙ„ Ø§Ù„Ø£Ù‚Ø³Ø§Ø·");

        VBox doc = new VBox(14);
        doc.setPadding(new Insets(24));
        doc.setStyle("-fx-background-color: white; -fx-font-family: 'Almarai', sans-serif;");
        doc.setPrefWidth(600);

        // Header
        VBox header = new VBox(4);
        header.setAlignment(Pos.CENTER);
        Label title = new Label("Ø¨ÙŠØªÙƒÙ… Ù„Ù„Ø£Ø«Ø§Ø« ÙˆØ§Ù„Ø£Ø¬Ù‡Ø²Ø© Ø§Ù„ÙƒÙ‡Ø±Ø¨Ø§Ø¦ÙŠØ©");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        Label sub = new Label("Ø¬Ø¯ÙˆÙ„ Ø§Ù„Ø£Ù‚Ø³Ø§Ø· Ø§Ù„Ù…Ø¹ØªÙ…Ø¯ Ù„Ù„Ø¹Ù‚Ø¯ Ø±Ù‚Ù…: " + contract.getContractNumber());
        sub.setStyle("-fx-font-size: 13px; -fx-text-fill: #1E6BFF; -fx-font-weight: bold;");
        header.getChildren().addAll(title, sub, new Separator());

        // Summary Info Cards
        HBox summary = new HBox(20);
        summary.setAlignment(Pos.CENTER);
        summary.setStyle("-fx-background-color: #F8FAFC; -fx-padding: 10; -fx-border-color: #E2E8F0; -fx-border-radius: 8; -fx-background-radius: 8;");
        summary.getChildren().addAll(
                new Label("Ø§Ù„Ø¹Ù…ÙŠÙ„: " + contract.getCustomerName()),
                new Label("Ø§Ù„Ù…Ø¨Ù„Øº Ø§Ù„Ø¥Ø¬Ù…Ø§Ù„ÙŠ: " + contract.getInstallmentPrice() + " Ø¯.Ø¬"),
                new Label("Ø§Ù„Ø¯ÙØ¹Ø© Ø§Ù„Ø£ÙˆÙ„Ù‰: " + contract.getDownPayment() + " Ø¯.Ø¬"),
                new Label("Ø§Ù„Ù…Ø¨Ù„Øº Ø§Ù„Ù…Ù‚Ø³Ø·: " + contract.getFinancedAmount() + " Ø¯.Ø¬")
        );

        // Schedule Table
        TableView<InstallmentItem> table = new TableView<>();
        table.setPrefHeight(260);

        TableColumn<InstallmentItem, Integer> colNum = new TableColumn<>("#");
        colNum.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getInstallmentNumber()));
        colNum.setPrefWidth(40);

        TableColumn<InstallmentItem, String> colDate = new TableColumn<>("ØªØ§Ø±ÙŠØ® Ø§Ù„Ø§Ø³ØªØ­Ù‚Ø§Ù‚");
        colDate.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().getDueDate() != null ? c.getValue().getDueDate().format(DATE_FMT) : "-"
        ));
        colDate.setPrefWidth(120);

        TableColumn<InstallmentItem, String> colAmount = new TableColumn<>("Ù‚ÙŠÙ…Ø© Ø§Ù„Ù‚Ø³Ø·");
        colAmount.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getAmountDue() + " Ø¯.Ø¬"));
        colAmount.setPrefWidth(110);

        TableColumn<InstallmentItem, String> colPaid = new TableColumn<>("Ø§Ù„Ù…Ø³Ø¯Ø¯");
        colPaid.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getAmountPaid() + " Ø¯.Ø¬"));
        colPaid.setPrefWidth(100);

        TableColumn<InstallmentItem, String> colRemaining = new TableColumn<>("Ø§Ù„Ù…ØªØ¨Ù‚ÙŠ");
        colRemaining.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getRemaining() + " Ø¯.Ø¬"));
        colRemaining.setPrefWidth(100);

        TableColumn<InstallmentItem, String> colStatus = new TableColumn<>("Ø§Ù„Ø­Ø§Ù„Ø©");
        colStatus.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(translateStatus(c.getValue().getStatus())));
        colStatus.setPrefWidth(90);

        table.getColumns().addAll(colNum, colDate, colAmount, colPaid, colRemaining, colStatus);
        if (contract.getSchedule() != null) {
            table.getItems().addAll(contract.getSchedule());
        }

        // Actions
        HBox actions = new HBox(12);
        actions.setAlignment(Pos.CENTER);
        Button btnPrint = new Button("ðŸ–¨ Ø·Ø¨Ø§Ø¹Ø© Ø¬Ø¯ÙˆÙ„ Ø§Ù„Ø£Ù‚Ø³Ø§Ø·");
        btnPrint.getStyleClass().add("btn-primary-solid");
        btnPrint.setStyle("-fx-background-color: #1E6BFF; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 6;");
        btnPrint.setOnAction(e -> executePrint(stage, doc));

        Button btnClose = new Button("Ø¥ØºÙ„Ø§Ù‚");
        btnClose.getStyleClass().add("action-btn-view");
        btnClose.setOnAction(e -> stage.close());
        actions.getChildren().addAll(btnPrint, btnClose);

        doc.getChildren().addAll(header, summary, table, new Separator(), actions);

        Scene scene = new Scene(new ScrollPane(doc), 640, 520);
        ThemeManager.registerScene(scene);
        RtlUtil.applyRtl(doc);
        stage.setScene(scene);
        stage.showAndWait();
    }

    public static void showContractDocument(CreditContractItem contract) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("Ø¹Ù‚Ø¯ Ø¨ÙŠØ¹ Ø¨Ø§Ù„ØªÙ‚Ø³ÙŠØ· ÙˆØ§Ù„ØªØ³Ù‡ÙŠÙ„Ø§Øª");

        VBox doc = new VBox(14);
        doc.setPadding(new Insets(24));
        doc.setStyle("-fx-background-color: white; -fx-font-family: 'Almarai', sans-serif;");
        doc.setPrefWidth(650);

        // Header
        VBox header = new VBox(4);
        header.setAlignment(Pos.CENTER);
        Label title = new Label("Ø¹Ù‚Ø¯ Ø¨ÙŠØ¹ Ø¨Ø§Ù„ØªÙ‚Ø³ÙŠØ· Ø§Ù„Ù…ÙŠØ³Ø±");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        Label no = new Label("Ø±Ù‚Ù… Ø§Ù„Ø¹Ù‚Ø¯: " + contract.getContractNumber());
        no.setStyle("-fx-font-size: 13px; -fx-text-fill: #1E6BFF; -fx-font-weight: bold;");
        header.getChildren().addAll(title, no, new Separator());

        // Parties
        GridPane parties = new GridPane();
        parties.setHgap(15);
        parties.setVgap(8);
        parties.setStyle("-fx-background-color: #F8FAFC; -fx-padding: 12; -fx-border-radius: 8; -fx-background-radius: 8; -fx-border-color: #E2E8F0;");

        parties.addRow(0, new Label("Ø§Ù„Ø·Ø±Ù Ø§Ù„Ø£ÙˆÙ„ (Ø§Ù„Ø¨Ø§Ø¦Ø¹):"), new Label("Ù…Ø¤Ø³Ø³Ø© Ø¨ÙŠØªÙƒÙ… Ù„Ù„Ø£Ø«Ø§Ø« ÙˆØ§Ù„ØªØ¬Ù‡ÙŠØ²Ø§Øª Ø§Ù„ÙƒÙ‡Ø±ÙˆÙ…Ù†Ø²Ù„ÙŠØ©"));
        parties.addRow(1, new Label("Ø§Ù„Ø·Ø±Ù Ø§Ù„Ø«Ø§Ù†ÙŠ (Ø§Ù„Ù…Ø´ØªØ±ÙŠ):"), new Label(contract.getCustomerName() + " â€” Ù‡Ø§ØªÙ: " + contract.getCustomerPhone()));
        parties.addRow(2, new Label("Ø­Ø§Ù„Ø© Ø§Ù„Ù…Ù„Ù Ø§Ù„Ø§Ø¦ØªÙ…Ø§Ù†ÙŠ:"), new Label("Ù…ÙƒØªÙ…Ù„ ÙˆÙ…ÙˆØ«Ù‚ (" + contract.getCreditFileCompletionPct() + "%)"));

        // Terms Table
        GridPane terms = new GridPane();
        terms.setHgap(15);
        terms.setVgap(8);
        terms.addRow(0, new Label("Ø³Ø¹Ø± Ø§Ù„Ø¨ÙŠØ¹ Ù†Ù‚Ø¯Ø§Ù‹:"), new Label(contract.getCashPrice() + " Ø¯.Ø¬"));
        terms.addRow(1, new Label("Ø¥Ø¬Ù…Ø§Ù„ÙŠ Ø³Ø¹Ø± Ø§Ù„ØªÙ‚Ø³ÙŠØ·:"), new Label(contract.getInstallmentPrice() + " Ø¯.Ø¬"));
        terms.addRow(2, new Label("Ø§Ù„Ø¯ÙØ¹Ø© Ø§Ù„Ø£ÙˆÙ„Ù‰ Ø§Ù„Ù…Ù‚Ø¯Ù…Ø©:"), new Label(contract.getDownPayment() + " Ø¯.Ø¬"));
        terms.addRow(3, new Label("Ø§Ù„Ù…Ø¨Ù„Øº Ø§Ù„Ù…Ù…Ù€ÙˆÙ‘Ù„ Ø¨Ø§Ù„ØªÙ‚Ø³ÙŠØ·:"), new Label(contract.getFinancedAmount() + " Ø¯.Ø¬"));
        terms.addRow(4, new Label("Ø¹Ø¯Ø¯ Ø§Ù„Ø£Ù‚Ø³Ø§Ø· Ø§Ù„Ø´Ù‡Ø±ÙŠØ©:"), new Label(contract.getNumInstallments() + " Ù‚Ø³Ø·Ø§Ù‹"));
        terms.addRow(5, new Label("Ù‚ÙŠÙ…Ø© Ø§Ù„Ù‚Ø³Ø· Ø§Ù„Ø´Ù‡Ø±ÙŠ:"), new Label(contract.getInstallmentAmount() + " Ø¯.Ø¬"));
        terms.addRow(6, new Label("ØªØ§Ø±ÙŠØ® Ø£ÙˆÙ„ Ø§Ø³ØªØ­Ù‚Ø§Ù‚:"), new Label(contract.getFirstDueDate() != null ? contract.getFirstDueDate().format(DATE_FMT) : "-"));
        terms.addRow(7, new Label("ÙØªØ±Ø© Ø§Ù„Ø³Ù…Ø§Ø­:"), new Label(contract.getGracePeriodDays() + " Ø£ÙŠØ§Ù… Ø¨Ø¹Ø¯ ØªØ§Ø±ÙŠØ® Ø§Ù„Ø§Ø³ØªØ­Ù‚Ø§Ù‚"));

        // Legal clause snippet
        Label clause = new Label(
                "ÙŠÙ„ØªØ²Ù… Ø§Ù„Ù…Ø´ØªØ±ÙŠ Ø¨Ø¯ÙØ¹ Ø§Ù„Ø£Ù‚Ø³Ø§Ø· ÙÙŠ Ù…ÙˆØ§Ø¹ÙŠØ¯Ù‡Ø§ Ø§Ù„Ù…Ø­Ø¯Ø¯Ø©. ÙÙŠ Ø­Ø§Ù„ Ø§Ù„ØªØ£Ø®Ø± Ø¹Ù† Ø§Ù„Ø³Ø¯Ø§Ø¯ Ø¨Ø¹Ø¯ ÙØªØ±Ø© Ø§Ù„Ø³Ù…Ø§Ø­ Ø§Ù„Ù‚Ø§Ù†ÙˆÙ†ÙŠØ©ØŒ " +
                "ÙŠØ­Ù‚ Ù„Ù„Ù…Ø¤Ø³Ø³Ø© Ø§ØªØ®Ø§Ø° ÙƒØ§ÙØ© Ø§Ù„Ø¥Ø¬Ø±Ø§Ø¡Ø§Øª Ø§Ù„Ù‚Ø§Ù†ÙˆÙ†ÙŠØ© ÙˆØ§Ù„Ù…Ø·Ø§Ù„Ø¨Ø© Ø¨ÙƒØ§Ù…Ù„ Ø§Ù„Ø±ØµÙŠØ¯ Ø§Ù„Ù…ØªØ¨Ù‚ÙŠ."
        );
        clause.setWrapText(true);
        clause.setStyle("-fx-font-size: 11px; -fx-text-fill: #334155; -fx-padding: 8; -fx-background-color: #F1F5F9; -fx-border-color: #CBD5E1; -fx-border-radius: 6; -fx-background-radius: 6;");

        // Signatures
        HBox sigs = new HBox(60);
        sigs.setAlignment(Pos.CENTER);
        sigs.setPadding(new Insets(20, 0, 10, 0));
        VBox sigCust = new VBox(25, new Label("ØªÙˆÙ‚ÙŠØ¹ Ø§Ù„Ù…Ø´ØªØ±ÙŠ Ù…Ø¹ Ø¹Ø¨Ø§Ø±Ø© (Ù‚Ø±Ø¦ ÙˆØµÙˆØ¯Ù‚ Ø¹Ù„ÙŠÙ‡):"), new Label("____________________________________"));
        VBox sigMgr = new VBox(25, new Label("Ø®ØªÙ… ÙˆØªÙˆÙ‚ÙŠØ¹ Ø§Ù„Ù…Ø¯ÙŠØ± Ø§Ù„Ù…Ø³Ø¤ÙˆÙ„:"), new Label("____________________________________"));
        sigs.getChildren().addAll(sigMgr, sigCust);

        // Actions
        HBox actions = new HBox(12);
        actions.setAlignment(Pos.CENTER);
        Button btnPrint = new Button("ðŸ–¨ Ø·Ø¨Ø§Ø¹Ø© Ø§Ù„Ø¹Ù‚Ø¯ Ø§Ù„Ø±Ø³Ù…ÙŠ");
        btnPrint.getStyleClass().add("btn-primary-solid");
        btnPrint.setStyle("-fx-background-color: #1E6BFF; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 6;");
        btnPrint.setOnAction(e -> executePrint(stage, doc));

        Button btnClose = new Button("Ø¥ØºÙ„Ø§Ù‚");
        btnClose.getStyleClass().add("action-btn-view");
        btnClose.setOnAction(e -> stage.close());
        actions.getChildren().addAll(btnPrint, btnClose);

        doc.getChildren().addAll(header, parties, terms, clause, new Separator(), sigs, new Separator(), actions);

        Scene scene = new Scene(new ScrollPane(doc), 680, 580);
        ThemeManager.registerScene(scene);
        RtlUtil.applyRtl(doc);
        stage.setScene(scene);
        stage.showAndWait();
    }

    public static void showReminderNotice(String customerName, String phone, String contractNumber, 
                                          int installmentNo, LocalDate dueDate, BigDecimal amountDue, 
                                          String ccpAccount, String ccpKey, String ccpRip) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("Ø¥Ø´Ø¹Ø§Ø± ØªØ°ÙƒÙŠØ± Ø¨Ù‚Ø³Ø· Ø´Ù‡Ø±ÙŠ");

        VBox doc = new VBox(14);
        doc.setPadding(new Insets(24));
        doc.setStyle("-fx-background-color: white; -fx-font-family: 'Almarai', sans-serif;");
        doc.setPrefWidth(500);

        // Header
        VBox header = new VBox(4);
        header.setAlignment(Pos.CENTER);
        Label title = new Label("Ø¨ÙŠØªÙƒÙ… Ù„Ù„Ø£Ø«Ø§Ø« ÙˆØ§Ù„ØªØ¬Ù‡ÙŠØ²Ø§Øª Ø§Ù„ÙƒÙ‡Ø±ÙˆÙ…Ù†Ø²Ù„ÙŠØ©");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        Label sub = new Label("Ø¥Ø´Ø¹Ø§Ø± ØªØ°ÙƒÙŠØ± Ø¨Ø§Ø³ØªØ­Ù‚Ø§Ù‚ Ù‚Ø³Ø· ØªÙ‚Ø³ÙŠØ·");
        sub.setStyle("-fx-font-size: 13px; -fx-text-fill: #1E6BFF; -fx-font-weight: bold;");
        header.getChildren().addAll(title, sub, new Separator());

        // Body
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(8);
        grid.setStyle("-fx-background-color: #F8FAFC; -fx-padding: 12; -fx-border-radius: 8; -fx-background-radius: 8; -fx-border-color: #E2E8F0;");

        grid.addRow(0, new Label("Ø§Ù„Ø³ÙŠØ¯(Ø©) Ø§Ù„Ù…Ø­ØªØ±Ù…(Ø©):"), new Label(customerName));
        grid.addRow(1, new Label("Ø±Ù‚Ù… Ø§Ù„Ù‡Ø§ØªÙ:"), new Label(phone));
        grid.addRow(2, new Label("Ø±Ù‚Ù… Ø¹Ù‚Ø¯ Ø§Ù„ØªÙ‚Ø³ÙŠØ·:"), new Label(contractNumber));
        grid.addRow(3, new Label("Ø§Ù„Ù‚Ø³Ø· Ø±Ù‚Ù…:"), new Label("Ø§Ù„Ù‚Ø³Ø· " + installmentNo));
        grid.addRow(4, new Label("ØªØ§Ø±ÙŠØ® Ø§Ù„Ø§Ø³ØªØ­Ù‚Ø§Ù‚:"), new Label(dueDate != null ? dueDate.format(DATE_FMT) : "-"));

        Label lblAmount = new Label(amountDue + " Ø¯.Ø¬");
        lblAmount.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1E6BFF;");
        grid.addRow(5, new Label("Ø§Ù„Ù…Ø¨Ù„Øº Ø§Ù„Ù…Ø³ØªØ­Ù‚:"), lblAmount);

        // CCP Payment Details
        VBox ccpBox = new VBox(6);
        ccpBox.setStyle("-fx-background-color: #EFF6FF; -fx-padding: 12; -fx-border-radius: 8; -fx-background-radius: 8; -fx-border-color: #BFDBFE;");
        Label lblCcpTitle = new Label("ðŸ“® Ø®ÙŠØ§Ø±Ø§Øª Ø§Ù„Ø¯ÙØ¹ Ø§Ù„Ù…ØªØ§Ø­Ø©: Ù†Ù‚Ø¯Ø§Ù‹ Ø¨Ø§Ù„Ù…Ø­Ù„ Ø£Ùˆ Ø¨Ø§Ù„ØªØ­ÙˆÙŠÙ„ Ø¹Ø¨Ø± CCP");
        lblCcpTitle.setStyle("-fx-font-weight: bold; -fx-text-fill: #1D4ED8; -fx-font-size: 12px;");
        Label lblCcpDetails = new Label("Ø­Ø³Ø§Ø¨ CCP: " + (ccpAccount != null ? ccpAccount : "â€”") 
                + " | Ø§Ù„Ù…ÙØªØ§Ø­ (ClÃ©): " + (ccpKey != null ? ccpKey : "â€”") 
                + (ccpRip != null && !ccpRip.isBlank() ? "\nRIP: " + ccpRip : ""));
        lblCcpDetails.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #1E40AF;");
        ccpBox.getChildren().addAll(lblCcpTitle, lblCcpDetails);

        Label noticeMsg = new Label("Ù†Ø±Ø¬Ùˆ Ù…Ù†ÙƒÙ… ØªØ³ÙˆÙŠØ© Ø§Ù„Ù‚Ø³Ø· Ù‚Ø¨Ù„ Ø£Ùˆ ÙÙŠ ØªØ§Ø±ÙŠØ® Ø§Ù„Ø§Ø³ØªØ­Ù‚Ø§Ù‚ Ù„ØªÙØ§Ø¯ÙŠ ØªØ±Ø§ÙƒÙ… Ø§Ù„Ù…Ø³ØªØ­Ù‚Ø§Øª. Ø´ÙƒØ±Ø§Ù‹ Ù„Ø«Ù‚ØªÙƒÙ… ÙˆÙˆÙØ§Ø¦ÙƒÙ….");
        noticeMsg.setWrapText(true);
        noticeMsg.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");

        // Actions
        HBox actions = new HBox(12);
        actions.setAlignment(Pos.CENTER);
        Button btnPrint = new Button("ðŸ–¨ Ø·Ø¨Ø§Ø¹Ø© Ø§Ù„Ø¥Ø´Ø¹Ø§Ø±");
        btnPrint.getStyleClass().add("btn-primary-solid");
        btnPrint.setStyle("-fx-background-color: #1E6BFF; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 6;");
        btnPrint.setOnAction(e -> executePrint(stage, doc));

        Button btnClose = new Button("Ø¥ØºÙ„Ø§Ù‚");
        btnClose.getStyleClass().add("action-btn-view");
        btnClose.setOnAction(e -> stage.close());
        actions.getChildren().addAll(btnPrint, btnClose);

        doc.getChildren().addAll(header, grid, ccpBox, noticeMsg, new Separator(), actions);

        Scene scene = new Scene(new ScrollPane(doc), 540, 480);
        ThemeManager.registerScene(scene);
        RtlUtil.applyRtl(doc);
        stage.setScene(scene);
        stage.showAndWait();
    }

    public static void showCustomerStatement(String customerName, String phone, BigDecimal creditLimit, 
                                             BigDecimal creditBalance, List<Map<String, Object>> transactions) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("ÙƒØ´Ù Ø­Ø³Ø§Ø¨ Ø§Ù„Ø¹Ù…ÙŠÙ„ ÙˆØ§Ù„Ø¹Ù…Ù„ÙŠØ§Øª");

        VBox doc = new VBox(14);
        doc.setPadding(new Insets(24));
        doc.setStyle("-fx-background-color: white; -fx-font-family: 'Almarai', sans-serif;");
        doc.setPrefWidth(680);

        // Header
        VBox header = new VBox(4);
        header.setAlignment(Pos.CENTER);
        Label title = new Label("Ø¨ÙŠØªÙƒÙ… Ù„Ù„Ø£Ø«Ø§Ø« ÙˆØ§Ù„Ø£Ø¬Ù‡Ø²Ø© Ø§Ù„ÙƒÙ‡Ø±ÙˆÙ…Ù†Ø²Ù„ÙŠØ©");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        Label sub = new Label("ÙƒØ´Ù Ø­Ø³Ø§Ø¨ Ø§Ù„Ø¹Ù…ÙŠÙ„: " + customerName + " (" + phone + ")");
        sub.setStyle("-fx-font-size: 14px; -fx-text-fill: #1E6BFF; -fx-font-weight: bold;");
        header.getChildren().addAll(title, sub, new Separator());

        // Balance Summary
        HBox summary = new HBox(20);
        summary.setAlignment(Pos.CENTER);
        summary.setStyle("-fx-background-color: #F8FAFC; -fx-padding: 10; -fx-border-color: #E2E8F0; -fx-border-radius: 8; -fx-background-radius: 8;");
        Label lblBal = new Label("Ø§Ù„Ø±ØµÙŠØ¯ Ø§Ù„Ù…Ø³ØªØ­Ù‚ Ø§Ù„Ø­Ø§Ù„ÙŠ: " + creditBalance + " Ø¯.Ø¬");
        lblBal.setStyle("-fx-font-weight: bold; -fx-text-fill: #EF4444; -fx-font-size: 13px;");
        Label lblLim = new Label("Ø³Ù‚Ù Ø§Ù„Ø§Ø¦ØªÙ…Ø§Ù† Ø§Ù„Ù…Ù…Ù†ÙˆØ­: " + creditLimit + " Ø¯.Ø¬");
        lblLim.setStyle("-fx-font-weight: bold; -fx-text-fill: #1E6BFF; -fx-font-size: 13px;");
        summary.getChildren().addAll(lblBal, lblLim);

        // Transactions Table
        TableView<Map<String, Object>> table = new TableView<>();
        table.setPrefHeight(260);

        TableColumn<Map<String, Object>, String> colDate = new TableColumn<>("Ø§Ù„ØªØ§Ø±ÙŠØ®");
        colDate.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().get("createdAt") != null ? c.getValue().get("createdAt").toString().substring(0, Math.min(10, c.getValue().get("createdAt").toString().length())) : "-"
        ));
        colDate.setPrefWidth(100);

        TableColumn<Map<String, Object>, String> colType = new TableColumn<>("Ù†ÙˆØ¹ Ø§Ù„Ø¹Ù…Ù„ÙŠØ©");
        colType.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().get("type") != null ? c.getValue().get("type").toString() : "-"
        ));
        colType.setPrefWidth(120);

        TableColumn<Map<String, Object>, String> colDesc = new TableColumn<>("Ø§Ù„Ø¨ÙŠØ§Ù† ÙˆØ§Ù„ØªÙØ§ØµÙŠÙ„");
        colDesc.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().get("description") != null ? c.getValue().get("description").toString() : "-"
        ));
        colDesc.setPrefWidth(200);

        TableColumn<Map<String, Object>, String> colAmount = new TableColumn<>("Ø§Ù„Ù…Ø¨Ù„Øº (Ø¯Ø¬)");
        colAmount.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().get("amount") != null ? c.getValue().get("amount").toString() + " Ø¯.Ø¬" : "-"
        ));
        colAmount.setPrefWidth(110);

        TableColumn<Map<String, Object>, String> colBalanceAfter = new TableColumn<>("Ø§Ù„Ø±ØµÙŠØ¯ Ø¨Ø¹Ø¯ Ø§Ù„Ø¹Ù…Ù„ÙŠØ©");
        colBalanceAfter.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().get("balanceAfter") != null ? c.getValue().get("balanceAfter").toString() + " Ø¯.Ø¬" : "-"
        ));
        colBalanceAfter.setPrefWidth(120);

        table.getColumns().addAll(colDate, colType, colDesc, colAmount, colBalanceAfter);
        if (transactions != null) {
            table.getItems().addAll(transactions);
        }

        // Actions
        HBox actions = new HBox(12);
        actions.setAlignment(Pos.CENTER);
        Button btnPrint = new Button("ðŸ–¨ Ø·Ø¨Ø§Ø¹Ø© ÙƒØ´Ù Ø§Ù„Ø­Ø³Ø§Ø¨");
        btnPrint.getStyleClass().add("btn-primary-solid");
        btnPrint.setStyle("-fx-background-color: #1E6BFF; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 20; -fx-background-radius: 6;");
        btnPrint.setOnAction(e -> executePrint(stage, doc));

        Button btnClose = new Button("Ø¥ØºÙ„Ø§Ù‚");
        btnClose.getStyleClass().add("action-btn-view");
        btnClose.setOnAction(e -> stage.close());
        actions.getChildren().addAll(btnPrint, btnClose);

        doc.getChildren().addAll(header, summary, table, new Separator(), actions);

        Scene scene = new Scene(new ScrollPane(doc), 720, 520);
        ThemeManager.registerScene(scene);
        RtlUtil.applyRtl(doc);
        stage.setScene(scene);
        stage.showAndWait();
    }

    private static void executePrint(Stage stage, javafx.scene.Node node) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job != null) {
            boolean success = job.printPage(node);
            if (success) {
                job.endJob();
            }
        }
    }

    private static String translateStatus(String s) {
        if (s == null) return "â€”";
        if (!I18n.isRtl()) return s;
        return switch (s) {
            case "PENDING_DUE" -> "Ù„Ù… ÙŠØ­Ù† Ù…ÙˆØ¹Ø¯Ù‡";
            case "DUE" -> "Ù…Ø³ØªØ­Ù‚";
            case "PENDING_VERIFICATION" -> "Ù‚ÙŠØ¯ Ø§Ù„ØªØ­Ù‚Ù‚ (CCP)";
            case "PENDING" -> "Ù‚ÙŠØ¯ Ø§Ù„Ø§Ù†ØªØ¸Ø§Ø±";
            case "PAID" -> "Ù…Ø³Ø¯Ø¯ âœ…";
            case "OVERDUE" -> "Ù…ØªØ£Ø®Ø± âš ï¸";
            case "PARTIAL", "PARTIALLY_PAID" -> "Ù…Ø³Ø¯Ø¯ Ø¬Ø²Ø¦ÙŠØ§Ù‹";
            case "CANCELLED" -> "Ù…Ù„ØºÙ‰";
            case "ACTIVE" -> "Ù†Ø´Ø·";
            case "COMPLETED" -> "Ù…ÙƒØªÙ…Ù„";
            default -> s;
        };
    }

    private static String translateMethod(String m) {
        if (m == null) return "â€”";
        if (!I18n.isRtl()) return m;
        return switch (m) {
            case "CASH" -> "Ù†Ù‚Ø¯Ø§Ù‹";
            case "CARD" -> "Ø¨Ø·Ø§Ù‚Ø© Ø¨Ù†ÙƒÙŠØ© / CIB";
            case "CCP_TRANSFER" -> "ØªØ­ÙˆÙŠÙ„ Ø¨Ø±ÙŠØ¯ Ø§Ù„Ø¬Ø²Ø§Ø¦Ø± (CCP)";
            case "BANK_TRANSFER" -> "ØªØ­ÙˆÙŠÙ„ Ø¨Ù†ÙƒÙŠ";
            default -> m;
        };
    }
}

