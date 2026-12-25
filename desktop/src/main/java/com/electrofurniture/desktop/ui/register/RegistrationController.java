package com.electrofurniture.desktop.ui.register;

import com.electrofurniture.desktop.DesktopApp;
import com.electrofurniture.desktop.core.api.ApiClient;
import com.electrofurniture.desktop.core.auth.UserSession;
import com.electrofurniture.desktop.core.i18n.I18n;
import com.electrofurniture.desktop.core.security.CredentialsStore;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import com.electrofurniture.desktop.core.licensing.DeviceFingerprint;
import com.electrofurniture.desktop.core.licensing.InstallationIdStore;
import com.electrofurniture.desktop.core.licensing.LicenseGuard;
import com.electrofurniture.desktop.core.licensing.LicensingClient;

public class RegistrationController {

    private static final Logger log = LoggerFactory.getLogger(RegistrationController.class);

    @FXML private ImageView imgLogo;
    @FXML private Label lblStepIndicator;
    @FXML private HBox stepIndicatorBar;

    @FXML private VBox stepStore;
    @FXML private VBox stepAdmin;
    @FXML private Label lblErrorStore;
    @FXML private Label lblErrorAdmin;

    @FXML private Button btnBack;
    @FXML private Button btnNext;
    @FXML private Hyperlink lnkGoToLogin;

    @FXML private TextField txtStoreName;
    @FXML private TextField txtStorePhone;
    @FXML private TextField txtStoreAddress;

    @FXML private TextField txtAdminFullName;
    @FXML private TextField txtAdminUsername;
    @FXML private PasswordField txtAdminPassword;
    @FXML private PasswordField txtAdminConfirm;

    private int currentStep = 1;

    @FXML
    public void initialize() {
        try {
            var is = getClass().getResourceAsStream("/images/logo.png");
            if (is != null && imgLogo != null) {
                imgLogo.setImage(new Image(is));
            }
        } catch (Exception ignored) {}

        updateStepUI();
    }

    private void updateStepUI() {
        boolean isStep1 = (currentStep == 1);
        stepStore.setVisible(isStep1);
        stepStore.setManaged(isStep1);
        stepAdmin.setVisible(!isStep1);
        stepAdmin.setManaged(!isStep1);

        if (lblErrorStore != null) {
            lblErrorStore.setVisible(false);
            lblErrorStore.setManaged(false);
        }
        if (lblErrorAdmin != null) {
            lblErrorAdmin.setVisible(false);
            lblErrorAdmin.setManaged(false);
        }

        btnBack.setDisable(isStep1);
        btnNext.setText(isStep1 ? "التالي: بيانات المسؤول ←" : "🚀 إنشاء الحساب وبدء الاستخدام");
        if (lblStepIndicator != null) {
            lblStepIndicator.setText(isStep1 ? "الخطوة 1 من 2: بيانات المتجر" : "الخطوة 2 من 2: حساب المسؤول");
        }
    }

    @FXML
    private void handleBack() {
        if (currentStep > 1) {
            currentStep--;
            updateStepUI();
        }
    }

    @FXML
    private void handleNext() {
        if (currentStep == 1) {
            if (txtStoreName.getText().isBlank()) {
                showError(lblErrorStore, "يرجى إدخال اسم المتجر للمتابعة");
                return;
            }
            currentStep = 2;
            updateStepUI();
        } else {
            submitSetup();
        }
    }

    private void submitSetup() {
        String fullName = txtAdminFullName.getText().trim();
        String username = txtAdminUsername.getText().trim();
        String password = txtAdminPassword.getText();
        String confirm = txtAdminConfirm.getText();

        if (fullName.isBlank() || username.isBlank() || password.isBlank()) {
            showError(lblErrorAdmin, "جميع الحقول المطلوبة يجب تعبئتها");
            return;
        }
        if (password.length() < 6) {
            showError(lblErrorAdmin, "كلمة المرور يجب أن لا تقل عن 6 أحرف");
            return;
        }
        if (!password.equals(confirm)) {
            showError(lblErrorAdmin, "كلمتا المرور غير متطابقتين");
            return;
        }

        btnNext.setDisable(true);
        btnNext.setText("جاري إنشاء الحساب...");

        // Check if setup is already initialized
        ApiClient.getInstance().getAsync("/api/v1/setup/status", JsonNode.class)
                .thenAccept(node -> {
                    boolean initialized = node != null && node.path("initialized").asBoolean(false);
                    if (initialized) {
                        // Store already initialized: Register new user under this store!
                        Platform.runLater(() -> doRegisterUser(username, password, fullName));
                    } else {
                        // First-time setup: Initialize store!
                        Platform.runLater(() -> doInitializeStore(username, password, fullName));
                    }
                })
                .exceptionally(ex -> {
                    Platform.runLater(() -> doRegisterUser(username, password, fullName));
                    return null;
                });
    }

    private void doInitializeStore(String username, String password, String fullName) {
        Map<String, String> body = new HashMap<>();
        body.put("storeName", txtStoreName.getText().trim());
        body.put("storePhone", txtStorePhone.getText().trim());
        body.put("storeAddress", txtStoreAddress.getText().trim());
        body.put("adminUsername", username);
        body.put("adminPassword", password);
        body.put("adminFullName", fullName);

        ApiClient.getInstance().postAsync("/api/v1/setup/initialize", body, JsonNode.class)
                .thenAccept(res -> Platform.runLater(() -> {
                    String storeId = res.path("storeId").asText();
                    autoLogin(storeId, username, password, fullName);
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        btnNext.setDisable(false);
                        btnNext.setText("🚀 إنشاء الحساب وبدء الاستخدام");
                        showError(lblErrorAdmin, "فشل تهيئة المتجر: " + (ex.getMessage() != null ? ex.getMessage() : "خطأ غير معروف"));
                    });
                    return null;
                });
    }

    private void doRegisterUser(String username, String password, String fullName) {
        Map<String, String> body = new HashMap<>();
        body.put("username", username);
        body.put("password", password);
        body.put("fullName", fullName);
        body.put("phone", txtStorePhone.getText().trim());
        body.put("storeName", txtStoreName.getText().trim());

        ApiClient.getInstance().postAsync("/api/v1/auth/register", body, JsonNode.class)
                .thenAccept(res -> Platform.runLater(() -> {
                    try {
                        CredentialsStore.save("", username, password);
                    } catch (Exception ignored) {}

                    String token = res.path("accessToken").asText();
                    JsonNode userNode = res.path("user");
                    String storeId = userNode.path("storeId").asText();

                    UserSession session = UserSession.getInstance();
                    if (!storeId.isBlank()) {
                        try { session.setStoreId(UUID.fromString(storeId)); } catch (Exception ignored) {}
                    }
                    session.setUsername(username);
                    session.setFullName(fullName);
                    session.setStoreName(txtStoreName.getText().trim());
                    session.setAccessToken(token);
                    session.setRoles(Set.of("ROLE_OWNER", "OWNER", "ROLE_ADMIN", "ROLE_MANAGER"));
                    session.setPermissions(Set.of("ALL", "SETTINGS_VIEW", "SETTINGS_UPDATE", "CREDIT_RATE_SETTINGS"));

                    LicenseGuard.start();
                    navigateToMain();
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        btnNext.setDisable(false);
                        btnNext.setText("🚀 إنشاء الحساب وبدء الاستخدام");
                        String msg = ex != null && ex.getMessage() != null ? ex.getMessage() : "";
                        if (msg.contains("مسجل مسبقاً") || msg.contains("409")) {
                            showError(lblErrorAdmin, "اسم المستخدم مسجل مسبقاً، يرجى اختيار اسم مستخدم آخر");
                        } else {
                            showError(lblErrorAdmin, "فشل تسجيل المستخدم: " + msg);
                        }
                    });
                    return null;
                });
    }

    private void autoLogin(String storeId, String username, String password, String fullName) {
        Map<String, String> body = new HashMap<>();
        body.put("username", username);
        body.put("password", password);
        if (storeId != null && !storeId.isBlank()) {
            body.put("storeId", storeId);
        }

        ApiClient.getInstance().postAsync("/api/v1/auth/login", body, JsonNode.class)
                .thenAccept(res -> Platform.runLater(() -> {
                    try {
                        CredentialsStore.save(storeId != null ? storeId : "", username, password);
                    } catch (Exception ignored) {}

                    String token = res.path("accessToken").asText();
                    JsonNode userNode = res.path("user");
                    String actualName = userNode.has("fullName") ? userNode.get("fullName").asText() : fullName;

                    UserSession session = UserSession.getInstance();
                    if (storeId != null && !storeId.isBlank()) {
                        try { session.setStoreId(UUID.fromString(storeId)); } catch (Exception ignored) {}
                    }
                    session.setUsername(username);
                    session.setStoreName(txtStoreName.getText().trim());
                    session.setFullName(actualName);
                    session.setAccessToken(token);
                    session.setRoles(Set.of("ROLE_OWNER", "OWNER", "ROLE_ADMIN", "ROLE_MANAGER"));
                    session.setPermissions(Set.of("ALL", "SETTINGS_VIEW", "SETTINGS_UPDATE", "CREDIT_RATE_SETTINGS"));

                    LicenseGuard.start();
                    navigateToMain();
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        btnNext.setDisable(false);
                        btnNext.setText("🚀 إنشاء الحساب وبدء الاستخدام");
                        showError(lblErrorAdmin, "تم إنشاء الحساب ولكن تعذر الدخول التلقائي: " + ex.getMessage());
                    });
                    return null;
                });
    }

    @FXML
    public void handleGoToLogin() {
        try {
            Stage stage = (Stage) btnNext.getScene().getWindow();
            ResourceBundle bundle = ResourceBundle.getBundle("i18n.messages", I18n.getLocale());
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"), bundle);
            Parent root = loader.load();

            Scene scene = new Scene(root, 1000, 720);
            ThemeManager.registerScene(scene);
            I18n.applyOrientation(scene);

            DesktopApp.setAppIcon(stage);
            stage.setTitle("تسجيل الدخول — ElectroMeuble Pro");
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (Exception e) {
            log.error("Failed to navigate to login: {}", e.getMessage(), e);
        }
    }

    private void navigateToMain() {
        try {
            Stage stage = (Stage) btnNext.getScene().getWindow();
            ResourceBundle bundle = ResourceBundle.getBundle("i18n.messages", I18n.getLocale());
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main_layout.fxml"), bundle);
            Parent root = loader.load();

            Scene scene = new Scene(root, 1380, 880);
            ThemeManager.registerScene(scene);
            I18n.applyOrientation(scene);

            DesktopApp.setAppIcon(stage);
            stage.setTitle("");
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (Exception e) {
            log.error("Failed to navigate to main: {}", e.getMessage(), e);
        }
    }

    private void showError(Label lbl, String msg) {
        if (lbl != null) {
            lbl.setText(msg);
            lbl.setVisible(true);
            lbl.setManaged(true);
        }
    }
}