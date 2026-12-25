package com.electrofurniture.desktop.ui.license;

import com.electrofurniture.desktop.core.i18n.RtlUtil;
import com.electrofurniture.desktop.core.licensing.DeviceFingerprint;
import com.electrofurniture.desktop.core.licensing.InstallationIdStore;
import com.electrofurniture.desktop.core.licensing.LicenseGuard;
import com.electrofurniture.desktop.core.licensing.LicenseState;
import com.electrofurniture.desktop.core.licensing.LicensingClient;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.Desktop;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

public class LicenseActivationDialog {

    private static final Logger log = LoggerFactory.getLogger(LicenseActivationDialog.class);

    public static void show(Stage owner) {
        show(owner, false);
    }

    public static void show(Stage owner, boolean forceExpired) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) stage.initOwner(owner);
        stage.setTitle("ØªÙØ¹ÙŠÙ„ ØªØ±Ø®ÙŠØµ Ø§Ù„Ø¨Ø±Ù†Ø§Ù…Ø¬ â€” ElectroMeublePro");

        VBox root = new VBox(14);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: white; -fx-font-family: 'Almarai', Tahoma, Arial;");
        root.setPrefWidth(480);
        root.setNodeOrientation(javafx.geometry.NodeOrientation.RIGHT_TO_LEFT);

        Label title = new Label("ðŸ›¡ï¸ ØªÙØ¹ÙŠÙ„ ØªØ±Ø®ÙŠØµ Ø¨Ø±Ù†Ø§Ù…Ø¬ ElectroMeublePro");
        title.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        LicenseState state = LicenseState.get();
        Label statusLbl = new Label();
        if (state.getMode() == LicenseState.Mode.FULL) {
            statusLbl.setText("Ø§Ù„Ø­Ø§Ù„Ø©: Ø§Ù„Ù†Ø³Ø®Ø© Ù…Ø±Ø®ØµØ© ÙˆÙ…ÙØ¹Ù„Ø© Ø¨Ø´ÙƒÙ„ ÙƒØ§Ù…Ù„ ÙˆØ¯Ø§Ø¦Ù… (PRO âœ…)");
            statusLbl.setStyle("-fx-text-fill: #059669; -fx-font-weight: bold; -fx-font-size: 13px;");
        } else if (state.getMode() == LicenseState.Mode.TRIAL) {
            statusLbl.setText("Ø§Ù„Ø­Ø§Ù„Ø©: ÙØªØ±Ø© ØªØ¬Ø±ÙŠØ¨ÙŠØ© Ù†Ø´Ø·Ø© (Ù…ØªØ¨Ù‚ÙŠ " + state.getDaysRemaining() + " ÙŠÙˆÙ…)");
            statusLbl.setStyle("-fx-text-fill: #0284C7; -fx-font-weight: bold; -fx-font-size: 13px;");
        } else {
            statusLbl.setText("Ø§Ù„Ø­Ø§Ù„Ø©: Ø§Ù†ØªÙ‡Øª Ø§Ù„ÙØªØ±Ø© Ø§Ù„ØªØ¬Ø±ÙŠØ¨ÙŠØ©. ÙŠØ±Ø¬Ù‰ Ø¥Ø¯Ø®Ø§Ù„ Ù…ÙØªØ§Ø­ Ø§Ù„ØªØ±Ø®ÙŠØµ Ù„Ù„Ù…ØªØ§Ø¨Ø¹Ø©.");
            statusLbl.setStyle("-fx-text-fill: #DC2626; -fx-font-weight: bold; -fx-font-size: 13px;");
        }

        String instId = InstallationIdStore.getOrCreate();
        String devId = DeviceFingerprint.generate();

        VBox infoBox = new VBox(6);
        infoBox.setStyle("-fx-background-color: #F8FAFC; -fx-padding: 12; -fx-border-color: #E2E8F0; -fx-border-radius: 8; -fx-background-radius: 8;");
        
        Label lblInst = new Label("Ù…Ø¹Ø±Ù‘Ù Ø§Ù„ØªØ«Ø¨ÙŠØª (Installation ID): " + instId);
        lblInst.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569; -fx-font-family: 'Almarai';");
        
        Button btnCopyId = new Button("ðŸ“‹ Ù†Ø³Ø® Ù…Ø¹Ø±Ù‘Ù Ø§Ù„Ø¬Ù‡Ø§Ø²");
        btnCopyId.setStyle("-fx-background-color: #EFF6FF; -fx-text-fill: #1E6BFF; -fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 3 8; -fx-background-radius: 4; -fx-cursor: hand;");
        btnCopyId.setOnAction(e -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(instId);
            Clipboard.getSystemClipboard().setContent(content);
            btnCopyId.setText("âœ” ØªÙ… Ø§Ù„Ù†Ø³Ø®!");
        });
        
        HBox idRow = new HBox(10, lblInst, btnCopyId);
        idRow.setAlignment(Pos.CENTER_LEFT);
        infoBox.getChildren().add(idRow);

        Label lblPrompt = new Label("Ù…ÙØªØ§Ø­ Ø§Ù„ØªØ±Ø®ÙŠØµ (License Key):");
        lblPrompt.setStyle("-fx-font-weight: bold; -fx-font-size: 12.5px; -fx-text-fill: #334155;");

        TextField txtKey = new TextField();
        txtKey.setPromptText("EMP-XXXX-XXXX-XXXX");
        txtKey.setStyle("-fx-font-size: 14px; -fx-padding: 8; -fx-border-color: #CBD5E1; -fx-border-radius: 6; -fx-background-radius: 6;");

        Label lblMsg = new Label();
        lblMsg.setVisible(false);
        lblMsg.setManaged(false);
        lblMsg.setWrapText(true);

        Button btnActivate = new Button("ðŸ”‘ ØªÙØ¹ÙŠÙ„ Ø§Ù„ØªØ±Ø®ÙŠØµ Ø§Ù„Ø¢Ù†");
        btnActivate.setStyle("-fx-background-color: #1E6BFF; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 13px; -fx-padding: 10 20; -fx-background-radius: 8; -fx-cursor: hand;");
        btnActivate.setMaxWidth(Double.MAX_VALUE);

        btnActivate.setOnAction(e -> {
            String key = txtKey.getText().trim();
            if (key.isBlank()) {
                lblMsg.setText("ÙŠØ±Ø¬Ù‰ Ø¥Ø¯Ø®Ø§Ù„ Ù…ÙØªØ§Ø­ Ø§Ù„ØªØ±Ø®ÙŠØµ");
                lblMsg.setStyle("-fx-text-fill: #DC2626; -fx-font-weight: bold;");
                lblMsg.setVisible(true);
                lblMsg.setManaged(true);
                return;
            }
            btnActivate.setDisable(true);
            btnActivate.setText("Ø¬Ø§Ø±ÙŠ Ø§Ù„ØªØ­Ù‚Ù‚ Ù…Ù† Ø§Ù„ØªØ±Ø®ÙŠØµ...");
            CompletableFuture.runAsync(() -> {
                LicensingClient.ActivateResult res = LicensingClient.activate(key, instId, devId);
                Platform.runLater(() -> {
                    btnActivate.setDisable(false);
                    btnActivate.setText("ðŸ”‘ ØªÙØ¹ÙŠÙ„ Ø§Ù„ØªØ±Ø®ÙŠØµ Ø§Ù„Ø¢Ù†");
                    if (res.success) {
                        state.setMode(LicenseState.Mode.FULL);
                        state.setStatus("ACTIVE");
                        LicenseGuard.start();
                        lblMsg.setText("âœ… ØªÙ… ØªÙØ¹ÙŠÙ„ Ø§Ù„Ø¨Ø±Ù†Ø§Ù…Ø¬ Ø¨Ù†Ø¬Ø§Ø­!");
                        lblMsg.setStyle("-fx-text-fill: #059669; -fx-font-weight: bold;");
                        lblMsg.setVisible(true);
                        lblMsg.setManaged(true);
                        stage.close();
                    } else {
                        lblMsg.setText("âŒ ÙØ´Ù„ Ø§Ù„ØªÙØ¹ÙŠÙ„: " + res.message);
                        lblMsg.setStyle("-fx-text-fill: #DC2626; -fx-font-weight: bold;");
                        lblMsg.setVisible(true);
                        lblMsg.setManaged(true);
                    }
                });
            });
        });

        Button btnWhatsApp = new Button("ðŸ’¬ Ø·Ù„Ø¨ Ù…ÙØªØ§Ø­ Ø§Ù„ØªÙØ¹ÙŠÙ„ Ø¹Ø¨Ø± ÙˆØ§ØªØ³Ø§Ø¨ (Ø§Ù„Ù…Ø·ÙˆØ±)");
        btnWhatsApp.setStyle("-fx-background-color: #25D366; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 12.5px; -fx-padding: 8 16; -fx-background-radius: 8; -fx-cursor: hand;");
        btnWhatsApp.setMaxWidth(Double.MAX_VALUE);
        btnWhatsApp.setOnAction(e -> {
            try {
                String text = "Ø·Ù„Ø¨ ØªÙØ¹ÙŠÙ„ ØªØ±Ø®ÙŠØµ ElectroMeublePro\nÙ…Ø¹Ø±Ù‘Ù Ø§Ù„ØªØ«Ø¨ÙŠØª: " + instId;
                String url = "https://wa.me/213542562194?text=" + URLEncoder.encode(text, StandardCharsets.UTF_8);
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                    Desktop.getDesktop().browse(new URI(url));
                }
            } catch (Exception ex) {
                log.warn("Could not open WhatsApp: {}", ex.getMessage());
            }
        });

        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_RIGHT);
        if (!forceExpired) {
            Button btnClose = new Button("Ø¥ØºÙ„Ø§Ù‚");
            btnClose.setStyle("-fx-background-color: #E2E8F0; -fx-text-fill: #334155; -fx-padding: 8 18; -fx-background-radius: 8; -fx-cursor: hand;");
            btnClose.setOnAction(e -> stage.close());
            actions.getChildren().add(btnClose);
        }

        root.getChildren().addAll(title, statusLbl, infoBox, lblPrompt, txtKey, lblMsg, btnActivate, btnWhatsApp, actions);
        RtlUtil.applyRtl(root);
        Scene scene = new Scene(root);
        ThemeManager.registerScene(scene);
        ThemeManager.applyTheme(scene);
        stage.setScene(scene);
        stage.show();
    }
}

