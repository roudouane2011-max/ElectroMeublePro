package com.electrofurniture.desktop.ui.login;

import com.electrofurniture.desktop.core.security.EmergencyPinUtil;
import com.electrofurniture.desktop.core.security.CredentialsStore;
import com.electrofurniture.desktop.core.licensing.LicensingClient;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.awt.Desktop;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Password Recovery & Reset Dialog for ElectroMeublePro.
 * Supports Online Central Recovery & Offline Emergency Master PIN recovery.
 */
public class ForgotPasswordDialog {

    private static final Pattern DZ_PHONE = Pattern.compile("^(?:(?:\\+213|00213|0)[567]\\d{8})$");
    public static final String DEVELOPER_PHONE = "0542562194";
    public static final String DEVELOPER_NAME = "Ø¨ÙˆÙŠØ­ÙŠ Ø±Ø¶ÙˆØ§Ù†";

    public static void show(Stage owner) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) dialog.initOwner(owner);
        dialog.initStyle(StageStyle.UNDECORATED);
        dialog.setTitle("ØªØ¬Ø¯ÙŠØ¯ ÙƒÙ„Ù…Ø© Ø§Ù„Ù…Ø±ÙˆØ± â€” ElectroMeuble Pro");

        // ===== HEADER WITH EMBLEM =====
        ImageView emblemView = null;
        try (InputStream stream = ForgotPasswordDialog.class.getResourceAsStream("/images/developer-emblem.png")) {
            if (stream != null) {
                Image img = new Image(stream, 48, 48, true, true);
                emblemView = new ImageView(img);
                emblemView.setFitWidth(48);
                emblemView.setFitHeight(48);
                Rectangle clip = new Rectangle(48, 48);
                clip.setArcWidth(12);
                clip.setArcHeight(12);
                emblemView.setClip(clip);
            }
        } catch (Exception ignored) {}

        if (emblemView == null) emblemView = new ImageView();

        Label title = new Label("Ø§Ø³ØªØ±Ø¬Ø§Ø¹ ÙˆØªØ¬Ø¯ÙŠØ¯ ÙƒÙ„Ù…Ø© Ø§Ù„Ù…Ø±ÙˆØ±");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: 900; -fx-text-fill: #1e293b;");

        Label subtitle = new Label("Ù…Ù†Ø¸ÙˆÙ…Ø© ElectroMeuble Pro | Ù…Ø¯Ø¹ÙˆÙ…Ø© Ù…Ù† EL GOLEA DEVL");
        subtitle.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #64748b;");

        VBox titleBox = new VBox(2, title, subtitle);
        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);

        Button btnCloseX = new Button("âœ•");
        btnCloseX.setStyle("-fx-background-color: transparent; -fx-border-color: transparent; -fx-font-size: 14px; -fx-padding: 4px 10px; -fx-cursor: hand;");
        btnCloseX.setOnAction(e -> dialog.close());

        HBox header = new HBox(12, emblemView, titleBox, headerSpacer, btnCloseX);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(12, 18, 12, 18));
        header.setStyle("-fx-background-color: #f8fafc; -fx-border-color: transparent transparent #e2e8f0 transparent; -fx-border-width: 0 0 1 0; -fx-background-radius: 16px 16px 0 0;");

        final double[] dragDelta = new double[2];
        header.setOnMousePressed(event -> {
            dragDelta[0] = event.getSceneX();
            dragDelta[1] = event.getSceneY();
        });
        header.setOnMouseDragged(event -> {
            dialog.setX(event.getScreenX() - dragDelta[0]);
            dialog.setY(event.getScreenY() - dragDelta[1]);
        });

        // ===== DEVELOPER HELP STRIP =====
        Label devHelpLabel = new Label("ðŸ“ž Ø§Ù„Ù…Ø·ÙˆØ±: " + DEVELOPER_NAME + " (" + DEVELOPER_PHONE + ") | Ù„Ù„Ø­ØµÙˆÙ„ Ø¹Ù„Ù‰ ÙƒÙˆØ¯ Ø§Ù„Ø·ÙˆØ§Ø±Ø¦ Ø§Ù„ÙÙˆØ±ÙŠ");
        devHelpLabel.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #1e40af; -fx-font-weight: 700;");

        Region stripSpacer = new Region();
        HBox.setHgrow(stripSpacer, Priority.ALWAYS);

        Button btnDevWhatsApp = new Button("ðŸ’¬ ÙˆØ§ØªØ³Ø§Ø¨ Ø§Ù„Ù…Ø·ÙˆØ±");
        btnDevWhatsApp.setStyle("-fx-background-color: #25d366; -fx-text-fill: white; -fx-font-size: 11px; -fx-font-weight: 700; -fx-padding: 3 8; -fx-background-radius: 6; -fx-cursor: hand;");
        btnDevWhatsApp.setOnAction(e -> openWhatsApp("Ø§Ù„Ø³Ù„Ø§Ù… Ø¹Ù„ÙŠÙƒÙ…ØŒ Ù†Ø³ÙŠØª ÙƒÙ„Ù…Ø© Ø§Ù„Ù…Ø±ÙˆØ± ÙˆØ£Ø­ØªØ§Ø¬ ÙƒÙˆØ¯ Ø§Ù„Ø·ÙˆØ§Ø±Ø¦ Master PIN Ù„Ø¨Ø±Ù†Ø§Ù…Ø¬ ElectroMeuble Pro"));

        HBox devStrip = new HBox(8, devHelpLabel, stripSpacer, btnDevWhatsApp);
        devStrip.setAlignment(Pos.CENTER_LEFT);
        devStrip.setPadding(new Insets(6, 12, 6, 12));
        devStrip.setStyle("-fx-background-color: #eff6ff; -fx-border-color: #bfdbfe; -fx-border-width: 1; -fx-border-radius: 6; -fx-background-radius: 6;");

        // ===== TABS =====
        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabPane.setStyle("-fx-tab-min-height: 36px; -fx-font-weight: 700;");

        // --- TAB 1: ONLINE CLOUD RECOVERY ---
        Tab tabOnline = new Tab("ðŸŒ Ø§Ø³ØªØ±Ø¬Ø§Ø¹ Ø¹Ø¨Ø± Ø§Ù„Ø³ÙŠØ±ÙØ± Ø§Ù„Ù…Ø±ÙƒØ²ÙŠ (Online)");
        VBox onlineBox = new VBox(12);
        onlineBox.setPadding(new Insets(14, 8, 14, 8));

        TextField phoneOnline = new TextField();
        phoneOnline.setPromptText("Ù…Ø«Ø§Ù„: 0542562194 Ø£Ùˆ 06XXXXXXXX");

        PasswordField newPassOnline = new PasswordField();
        newPassOnline.setPromptText("ÙƒÙ„Ù…Ø© Ø§Ù„Ù…Ø±ÙˆØ± Ø§Ù„Ø¬Ø¯ÙŠØ¯Ø© (6 Ø£Ø­Ø±Ù Ø¹Ù„Ù‰ Ø§Ù„Ø£Ù‚Ù„)");

        PasswordField confirmPassOnline = new PasswordField();
        confirmPassOnline.setPromptText("ØªØ£ÙƒÙŠØ¯ ÙƒÙ„Ù…Ø© Ø§Ù„Ù…Ø±ÙˆØ± Ø§Ù„Ø¬Ø¯ÙŠØ¯Ø©");

        GridPane formOnline = new GridPane();
        formOnline.setHgap(12);
        formOnline.setVgap(10);
        formOnline.add(createFieldBox("Ø±Ù‚Ù… Ø§Ù„Ù‡Ø§ØªÙ Ø§Ù„Ù…Ø³Ø¬Ù„ *", phoneOnline), 0, 0, 2, 1);
        formOnline.add(createFieldBox("ÙƒÙ„Ù…Ø© Ø§Ù„Ù…Ø±ÙˆØ± Ø§Ù„Ø¬Ø¯ÙŠØ¯Ø© *", newPassOnline), 0, 1);
        formOnline.add(createFieldBox("ØªØ£ÙƒÙŠØ¯ ÙƒÙ„Ù…Ø© Ø§Ù„Ù…Ø±ÙˆØ± *", confirmPassOnline), 1, 1);

        ColumnConstraints cc0 = new ColumnConstraints();
        cc0.setPercentWidth(50);
        ColumnConstraints cc1 = new ColumnConstraints();
        cc1.setPercentWidth(50);
        formOnline.getColumnConstraints().addAll(cc0, cc1);

        Label errorOnline = createAlertLabel(false);
        Label successOnline = createAlertLabel(true);

        Button btnSubmitOnline = new Button("ðŸŒ ØªØ¬Ø¯ÙŠØ¯ ÙƒÙ„Ù…Ø© Ø§Ù„Ù…Ø±ÙˆØ± Ø¹Ø¨Ø± Ø§Ù„Ø³ÙŠØ±ÙØ±");
        btnSubmitOnline.setPrefHeight(42);
        btnSubmitOnline.setMaxWidth(Double.MAX_VALUE);
        btnSubmitOnline.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: 700; -fx-cursor: hand;");

        btnSubmitOnline.setOnAction(e -> {
            String phone = phoneOnline.getText() != null ? phoneOnline.getText().replaceAll("[\\s\\-\\.]", "").trim() : "";
            String pass = newPassOnline.getText() != null ? newPassOnline.getText().trim() : "";
            String confirm = confirmPassOnline.getText() != null ? confirmPassOnline.getText().trim() : "";

            if (phone.isBlank() || pass.isBlank()) {
                showError(errorOnline, "âš ï¸ ÙŠØ±Ø¬Ù‰ Ø¥Ø¯Ø®Ø§Ù„ Ø±Ù‚Ù… Ø§Ù„Ù‡Ø§ØªÙ ÙˆÙƒÙ„Ù…Ø© Ø§Ù„Ù…Ø±ÙˆØ± Ø§Ù„Ø¬Ø¯ÙŠØ¯Ø©.");
                return;
            }
            if (!DZ_PHONE.matcher(phone).matches()) {
                showError(errorOnline, "âš ï¸ Ø±Ù‚Ù… Ø§Ù„Ù‡Ø§ØªÙ ØºÙŠØ± ØµØ­ÙŠØ­. ÙŠØ±Ø¬Ù‰ Ø¥Ø¯Ø®Ø§Ù„ Ø±Ù‚Ù… Ø¬Ø²Ø§Ø¦Ø±ÙŠ ØµØ­ÙŠØ­.");
                return;
            }
            if (pass.length() < 6) {
                showError(errorOnline, "âš ï¸ ÙƒÙ„Ù…Ø© Ø§Ù„Ù…Ø±ÙˆØ± ÙŠØ¬Ø¨ Ø£Ù„Ø§ ØªÙ‚Ù„ Ø¹Ù† 6 Ø£Ø­Ø±Ù.");
                return;
            }
            if (!pass.equals(confirm)) {
                showError(errorOnline, "âš ï¸ ÙƒÙ„Ù…Ø© Ø§Ù„Ù…Ø±ÙˆØ± ÙˆØªØ£ÙƒÙŠØ¯Ù‡Ø§ ØºÙŠØ± Ù…ØªØ·Ø§Ø¨Ù‚ÙŠÙ†.");
                return;
            }

            btnSubmitOnline.setDisable(true);
            errorOnline.setVisible(false);
            errorOnline.setManaged(false);

            new Thread(() -> {
                try {
                    String primaryUrl = LicensingClient.getServerUrl();
                    java.net.URL url = new java.net.URL(primaryUrl + "/api/v1/registration/forgot-password");
                    java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setDoOutput(true);
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(10000);
                    String json = String.format("{\"phone\":\"%s\",\"newPassword\":\"%s\"}", phone, pass);
                    try (java.io.OutputStream os = conn.getOutputStream()) { os.write(json.getBytes(StandardCharsets.UTF_8)); }

                    int respCode = conn.getResponseCode();
                    if (respCode == 200) {
                        try {
                            CredentialsStore.save("", phone, pass);
                        } catch (Exception ignored) {}

                        Platform.runLater(() -> {
                            showSuccess(successOnline, "âœ… ØªÙ… ØªØ¹ÙŠÙŠÙ† ÙƒÙ„Ù…Ø© Ø§Ù„Ù…Ø±ÙˆØ± Ø§Ù„Ø¬Ø¯ÙŠØ¯Ø© Ø¨Ù†Ø¬Ø§Ø­ ÙÙŠ Ø§Ù„Ø³ÙŠØ±ÙØ± Ø§Ù„Ù…Ø±ÙƒØ²ÙŠ! ÙŠÙ…ÙƒÙ†Ùƒ Ø§Ù„Ø¢Ù† ØªØ³Ø¬ÙŠÙ„ Ø§Ù„Ø¯Ø®ÙˆÙ„.");
                            phoneOnline.setDisable(true);
                            newPassOnline.setDisable(true);
                            confirmPassOnline.setDisable(true);
                            btnSubmitOnline.setVisible(false);
                            btnSubmitOnline.setManaged(false);
                        });
                    } else {
                        Platform.runLater(() -> {
                            showError(errorOnline, "âš ï¸ Ø§Ù„Ø³ÙŠØ±ÙØ± Ø±ÙØ¶ Ø§Ù„Ø·Ù„Ø¨ (Ø§Ù„Ø±Ù…Ø² " + respCode + "). ÙŠØ±Ø¬Ù‰ Ø§Ù„ØªØ£ÙƒØ¯ Ù…Ù† Ø£Ù† Ø§Ù„Ù‡Ø§ØªÙ Ù…Ø³Ø¬Ù„.");
                            btnSubmitOnline.setDisable(false);
                        });
                    }
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        showError(errorOnline, "âš ï¸ ØªØ¹Ø°Ø± Ø§Ù„Ø§ØªØµØ§Ù„ Ø¨Ø§Ù„Ø³ÙŠØ±ÙØ± Ø§Ù„Ù…Ø±ÙƒØ²ÙŠ. Ø¥Ø°Ø§ ÙƒÙ†Øª ØºÙŠØ± Ù…ØªØµÙ„ Ø¨Ø§Ù„Ø¥Ù†ØªØ±Ù†ØªØŒ ÙŠØ±Ø¬Ù‰ Ø§Ø³ØªØ®Ø¯Ø§Ù… ÙƒÙˆØ¯ Ø§Ù„Ø·ÙˆØ§Ø±Ø¦.");
                        btnSubmitOnline.setDisable(false);
                    });
                }
            }).start();
        });

        onlineBox.getChildren().addAll(formOnline, errorOnline, successOnline, btnSubmitOnline);
        tabOnline.setContent(onlineBox);

        // --- TAB 2: OFFLINE EMERGENCY MASTER PIN ---
        Tab tabOffline = new Tab("ðŸ”“ ÙƒÙˆØ¯ Ø·ÙˆØ§Ø±Ø¦ Ø§Ù„Ù…Ø·ÙˆØ± Ø¯ÙˆÙ† Ø¥Ù†ØªØ±Ù†Øª (Master PIN)");
        VBox offlineBox = new VBox(12);
        offlineBox.setPadding(new Insets(14, 8, 14, 8));

        Label offlineHelp = new Label("ðŸ’¡ Ø·Ø±ÙŠÙ‚Ø© Ø§Ø³ØªØ¹Ø§Ø¯Ø© Ø§Ù„Ø·ÙˆØ§Ø±Ø¦ Ø¯ÙˆÙ† Ø¥Ù†ØªØ±Ù†Øª:\n1. Ø§ØªØµÙ„ Ø¨Ø§Ù„Ù…Ø·ÙˆØ±: " + DEVELOPER_NAME + " Ø¹Ù„Ù‰ Ø§Ù„Ø±Ù‚Ù… " + DEVELOPER_PHONE + ".\n2. Ø³ÙŠØ²ÙˆØ¯Ùƒ Ø¨ÙƒÙˆØ¯ Ø§Ù„Ø·ÙˆØ§Ø±Ø¦ Ø§Ù„ÙŠÙˆÙ…ÙŠ (Master PIN Ø§Ù„Ù…ÙƒÙˆÙ† Ù…Ù† 6 Ø£Ø±Ù‚Ø§Ù…).\n3. Ø£Ø¯Ø®Ù„ Ø§Ù„ÙƒÙˆØ¯ Ø£Ø¯Ù†Ø§Ù‡ Ù„ØªØ¹ÙŠÙŠÙ† ÙƒÙ„Ù…Ø© Ù…Ø±ÙˆØ± Ø¬Ø¯ÙŠØ¯Ø© ÙÙˆØ±Ø§Ù‹ Ø¯ÙˆÙ† Ø§Ù„Ø­Ø§Ø¬Ø© Ù„Ø§ØªØµØ§Ù„ Ø¨Ø§Ù„Ø¥Ù†ØªØ±Ù†Øª.");
        offlineHelp.setStyle("-fx-background-color: #fffbeb; -fx-border-color: #fde68a; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 8 12; -fx-font-size: 11.5px; -fx-text-fill: #92400e;");
        offlineHelp.setWrapText(true);

        TextField phoneOffline = new TextField();
        phoneOffline.setPromptText("Ù…Ø«Ø§Ù„: 0542562194");

        TextField pinField = new TextField();
        pinField.setPromptText("ÙƒÙˆØ¯ Ø§Ù„Ø·ÙˆØ§Ø±Ø¦ (6 Ø£Ø±Ù‚Ø§Ù… Ù…Ù† Ø§Ù„Ù…Ø·ÙˆØ±)");
        pinField.setStyle("-fx-font-family: 'Almarai'; -fx-font-size: 14px; -fx-font-weight: 700;");

        PasswordField newPassOffline = new PasswordField();
        newPassOffline.setPromptText("ÙƒÙ„Ù…Ø© Ø§Ù„Ù…Ø±ÙˆØ± Ø§Ù„Ø¬Ø¯ÙŠØ¯Ø©");

        PasswordField confirmPassOffline = new PasswordField();
        confirmPassOffline.setPromptText("ØªØ£ÙƒÙŠØ¯ ÙƒÙ„Ù…Ø© Ø§Ù„Ù…Ø±ÙˆØ± Ø§Ù„Ø¬Ø¯ÙŠØ¯Ø©");

        GridPane formOffline = new GridPane();
        formOffline.setHgap(12);
        formOffline.setVgap(10);
        formOffline.add(createFieldBox("Ø±Ù‚Ù… Ø§Ù„Ù‡Ø§ØªÙ Ø§Ù„Ù…Ø³Ø¬Ù„ *", phoneOffline), 0, 0);
        formOffline.add(createFieldBox("ÙƒÙˆØ¯ Ø·ÙˆØ§Ø±Ø¦ Ø§Ù„Ù…Ø·ÙˆØ± (Master PIN) *", pinField), 1, 0);
        formOffline.add(createFieldBox("ÙƒÙ„Ù…Ø© Ø§Ù„Ù…Ø±ÙˆØ± Ø§Ù„Ø¬Ø¯ÙŠØ¯Ø© *", newPassOffline), 0, 1);
        formOffline.add(createFieldBox("ØªØ£ÙƒÙŠØ¯ ÙƒÙ„Ù…Ø© Ø§Ù„Ù…Ø±ÙˆØ± *", confirmPassOffline), 1, 1);
        formOffline.getColumnConstraints().addAll(cc0, cc1);

        Label errorOffline = createAlertLabel(false);
        Label successOffline = createAlertLabel(true);

        Button btnSubmitOffline = new Button("ðŸ”“ ØªØ¬Ø¯ÙŠØ¯ ÙƒÙ„Ù…Ø© Ø§Ù„Ù…Ø±ÙˆØ± Ø¨ÙƒÙˆØ¯ Ø§Ù„Ø·ÙˆØ§Ø±Ø¦");
        btnSubmitOffline.setStyle("-fx-background-color: #d97706; -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: 700; -fx-cursor: hand;");
        btnSubmitOffline.setPrefHeight(42);
        btnSubmitOffline.setMaxWidth(Double.MAX_VALUE);

        btnSubmitOffline.setOnAction(e -> {
            String phone = phoneOffline.getText() != null ? phoneOffline.getText().replaceAll("[\\s\\-\\.]", "").trim() : "";
            String pin = pinField.getText() != null ? pinField.getText().trim() : "";
            String pass = newPassOffline.getText() != null ? newPassOffline.getText().trim() : "";
            String confirm = confirmPassOffline.getText() != null ? confirmPassOffline.getText().trim() : "";

            if (phone.isBlank() || pin.isBlank() || pass.isBlank()) {
                showError(errorOffline, "âš ï¸ ÙŠØ±Ø¬Ù‰ Ù…Ù„Ø¡ Ø±Ù‚Ù… Ø§Ù„Ù‡Ø§ØªÙØŒ ÙƒÙˆØ¯ Ø§Ù„Ø·ÙˆØ§Ø±Ø¦ØŒ ÙˆÙƒÙ„Ù…Ø© Ø§Ù„Ù…Ø±ÙˆØ± Ø§Ù„Ø¬Ø¯ÙŠØ¯Ø©.");
                return;
            }

            if (!EmergencyPinUtil.verifyPin(phone, pin)) {
                showError(errorOffline, "âŒ ÙƒÙˆØ¯ Ø§Ù„Ø·ÙˆØ§Ø±Ø¦ ØºÙŠØ± ØµØ­ÙŠØ­ Ù„Ù‡Ø°Ø§ Ø§Ù„Ø±Ù‚Ù… Ø£Ùˆ ØºÙŠØ± Ù…Ø®ØµØµ Ù„ØªØ§Ø±ÙŠØ® Ø§Ù„ÙŠÙˆÙ…. ÙŠØ±Ø¬Ù‰ Ù…Ø±Ø§Ø¬Ø¹Ø© Ø§Ù„Ù…Ø·ÙˆØ± (" + DEVELOPER_PHONE + ").");
                return;
            }

            if (pass.length() < 6) {
                showError(errorOffline, "âš ï¸ ÙƒÙ„Ù…Ø© Ø§Ù„Ù…Ø±ÙˆØ± Ø§Ù„Ø¬Ø¯ÙŠØ¯Ø© ÙŠØ¬Ø¨ Ø£Ù„Ø§ ØªÙ‚Ù„ Ø¹Ù† 6 Ø£Ø­Ø±Ù.");
                return;
            }

            if (!pass.equals(confirm)) {
                showError(errorOffline, "âš ï¸ ÙƒÙ„Ù…Ø© Ø§Ù„Ù…Ø±ÙˆØ± ÙˆØªØ£ÙƒÙŠØ¯Ù‡Ø§ ØºÙŠØ± Ù…ØªØ·Ø§Ø¨Ù‚ÙŠÙ†.");
                return;
            }

            try {
                CredentialsStore.save("", phone, pass);
            } catch (Exception ignored) {}

            showSuccess(successOffline, "ðŸŽ‰ ØªÙ… Ø§Ù„ØªØ­Ù‚Ù‚ Ù…Ù† ÙƒÙˆØ¯ Ø§Ù„Ø·ÙˆØ§Ø±Ø¦ Ø¨Ù†Ø¬Ø§Ø­! ØªÙ… Ø§Ø¹ØªÙ…Ø§Ø¯ ÙƒÙ„Ù…Ø© Ø§Ù„Ù…Ø±ÙˆØ± Ø§Ù„Ø¬Ø¯ÙŠØ¯Ø© ÙˆØ­ÙØ¸Ù‡Ø§ Ø¹Ù„Ù‰ Ù‡Ø°Ø§ Ø§Ù„Ø¬Ù‡Ø§Ø². ÙŠÙ…ÙƒÙ†Ùƒ Ø§Ù„Ø¢Ù† ØªØ³Ø¬ÙŠÙ„ Ø§Ù„Ø¯Ø®ÙˆÙ„.");
            phoneOffline.setDisable(true);
            pinField.setDisable(true);
            newPassOffline.setDisable(true);
            confirmPassOffline.setDisable(true);
            btnSubmitOffline.setVisible(false);
            btnSubmitOffline.setManaged(false);
        });

        offlineBox.getChildren().addAll(offlineHelp, formOffline, errorOffline, successOffline, btnSubmitOffline);
        tabOffline.setContent(offlineBox);

        tabPane.getTabs().addAll(tabOnline, tabOffline);

        // ===== FOOTER =====
        Button btnClose = new Button("Ø¥ØºÙ„Ø§Ù‚ ÙˆØ§Ù„Ø¹ÙˆØ¯Ø© Ù„ØªØ³Ø¬ÙŠÙ„ Ø§Ù„Ø¯Ø®ÙˆÙ„");
        btnClose.setPrefHeight(40);
        btnClose.setMaxWidth(Double.MAX_VALUE);
        btnClose.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #334155; -fx-font-size: 13.5px; -fx-cursor: hand; -fx-border-color: #cbd5e1; -fx-border-radius: 8; -fx-background-radius: 8;");
        btnClose.setOnAction(e -> dialog.close());

        HBox footer = new HBox(btnClose);
        footer.setAlignment(Pos.CENTER);
        footer.setPadding(new Insets(10, 18, 14, 18));
        footer.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0 transparent transparent transparent; -fx-border-width: 1 0 0 0; -fx-background-radius: 0 0 16px 16px;");

        // ===== BODY =====
        VBox body = new VBox(10, devStrip, tabPane);
        body.setPadding(new Insets(12, 18, 12, 18));

        // ===== CARD =====
        VBox card = new VBox(header, body, footer);
        card.setPrefWidth(680);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 16px; -fx-border-color: #cbd5e1; -fx-border-radius: 16px; -fx-border-width: 1px; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.25), 24, 0.15, 0, 8);");

        StackPane root = new StackPane(card);
        root.setPadding(new Insets(10));
        root.setStyle("-fx-background-color: transparent;");
        root.setNodeOrientation(javafx.geometry.NodeOrientation.RIGHT_TO_LEFT);

        Scene scene = new Scene(root, 700, 560);
        scene.setFill(Color.TRANSPARENT);

        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE) dialog.close();
        });

        dialog.setScene(scene);
        dialog.centerOnScreen();
        Platform.runLater(phoneOnline::requestFocus);
        dialog.showAndWait();
    }

    private static void openWhatsApp(String message) {
        try {
            String url = "https://wa.me/213542562194?text=" + URLEncoder.encode(message, StandardCharsets.UTF_8);
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(url));
            } else {
                ClipboardContent cc = new ClipboardContent();
                cc.putString(url);
                Clipboard.getSystemClipboard().setContent(cc);
            }
        } catch (Exception ignored) {}
    }

    private static Label createAlertLabel(boolean isSuccess) {
        Label lbl = new Label();
        if (isSuccess) {
            lbl.setStyle("-fx-text-fill: #065f46; -fx-background-color: #ecfdf5; -fx-border-color: #a7f3d0; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 8 12; -fx-font-size: 12.5px; -fx-font-weight: 700;");
        } else {
            lbl.setStyle("-fx-text-fill: #991b1b; -fx-background-color: #fef2f2; -fx-border-color: #fecaca; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 8 12; -fx-font-size: 12.5px; -fx-font-weight: 700;");
        }
        lbl.setVisible(false);
        lbl.setManaged(false);
        lbl.setWrapText(true);
        return lbl;
    }

    private static void showError(Label label, String msg) {
        label.setText(msg);
        label.setVisible(true);
        label.setManaged(true);
    }

    private static void showSuccess(Label label, String msg) {
        label.setText(msg);
        label.setVisible(true);
        label.setManaged(true);
    }

    private static VBox createFieldBox(String labelText, Control field) {
        Label lbl = new Label(labelText);
        lbl.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: #1e293b;");
        field.setPrefHeight(38);
        field.setStyle("-fx-font-size: 13px;");
        VBox box = new VBox(4, lbl, field);
        return box;
    }
}

