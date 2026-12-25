package com.electrofurniture.desktop;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.electrofurniture.desktop.core.i18n.I18n;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ResourceBundle;

public class DesktopApp extends Application {

    private static final Logger log = LoggerFactory.getLogger(DesktopApp.class);

    @Override
    public void start(Stage primaryStage) {
        try {
            com.electrofurniture.desktop.core.licensing.LicenseGuard.start();
            showLogin(primaryStage);
            checkIfSetupNeeded(primaryStage);
        } catch (Exception e) {
            log.error("Fatal error starting desktop client: {}", e.getMessage(), e);
        }
    }

    private void showLogin(Stage stage) throws Exception {
        ResourceBundle bundle = ResourceBundle.getBundle("i18n.messages", I18n.getLocale());
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"), bundle);
        Parent root = loader.load();

        Scene scene = new Scene(root, 1000, 720);
        ThemeManager.registerScene(scene);
        I18n.applyOrientation(scene);

        setAppIcon(stage);
        stage.setTitle("تسجيل الدخول — ElectroMeuble Pro");
        stage.setScene(scene);
        stage.setMinWidth(960);
        stage.setMinHeight(680);
        stage.centerOnScreen();
        stage.show();

        log.info("ElectroMeuble Pro Desktop Client Login started.");
    }

    private void checkIfSetupNeeded(Stage stage) {
        ApiClient.getInstance().getAsync("/api/v1/setup/status", JsonNode.class)
                .thenAccept(node -> {
                    boolean initialized = node != null && node.path("initialized").asBoolean(false);
                    if (!initialized) {
                        Platform.runLater(() -> showRegistration(stage));
                    }
                })
                .exceptionally(ex -> {
                    log.warn("Could not check setup status: {}", ex.getMessage());
                    return null;
                });
    }

    private void showRegistration(Stage stage) {
        try {
            ResourceBundle bundle = ResourceBundle.getBundle("i18n.messages", I18n.getLocale());
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/registration.fxml"), bundle);
            Parent root = loader.load();

            Scene scene = new Scene(root, 1000, 720);
            ThemeManager.registerScene(scene);
            I18n.applyOrientation(scene);

            setAppIcon(stage);
            stage.setTitle("إنشاء متجر جديد — ElectroMeuble Pro");
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (Exception e) {
            log.error("Failed to show registration: {}", e.getMessage(), e);
        }
    }

    public static void setAppIcon(Stage stage) {
        if (stage == null) return;
        try {
            var is = DesktopApp.class.getResourceAsStream("/images/logo.png");
            if (is != null) {
                stage.getIcons().setAll(new javafx.scene.image.Image(is));
            }
        } catch (Exception e) {
            log.warn("Could not set application icon: {}", e.getMessage());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}