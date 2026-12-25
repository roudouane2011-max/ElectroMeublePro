package com.electrofurniture.desktop.ui.login;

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
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import com.electrofurniture.desktop.core.i18n.RtlUtil;
import com.electrofurniture.desktop.core.licensing.LicenseGuard;

public class LoginController {

    private static final Logger log = LoggerFactory.getLogger(LoginController.class);

    @FXML private Label lblTagline;
    @FXML private Label lblConnDot;
    @FXML private Label lblConnStatus;
    @FXML private Hyperlink lnkRetry;
    @FXML private Label lblVersion;
    @FXML private ComboBox<String> cbLanguage;
    @FXML private Button btnThemeToggle;
    @FXML private Label lblError;
    @FXML private TextField txtStoreId;
    @FXML private TextField txtUsername;
    @FXML private PasswordField txtPassword;
    @FXML private CheckBox chkRememberMe;
    @FXML private Hyperlink lnkClearSaved;
    @FXML private Button btnLogin;
    @FXML private ProgressIndicator progressIndicator;

    @FXML
    public void initialize() {
        // Language selector
        String arLabel = "\u0627\u0644\u0639\u0631\u0628\u064A\u0629";
        String frLabel = "Fran\u00E7ais";
        String enLabel = "English";

        cbLanguage.getItems().addAll(arLabel, frLabel, enLabel);
        String currentLang = I18n.getLocale().getLanguage();
        if ("fr".equalsIgnoreCase(currentLang)) {
            cbLanguage.setValue(frLabel);
        } else if ("en".equalsIgnoreCase(currentLang)) {
            cbLanguage.setValue(enLabel);
        } else {
            cbLanguage.setValue(arLabel);
        }

        cbLanguage.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (arLabel.equals(newVal)) {
                I18n.setLocale(Locale.forLanguageTag("ar"));
            } else if (frLabel.equals(newVal)) {
                I18n.setLocale(Locale.forLanguageTag("fr"));
            } else if (enLabel.equals(newVal)) {
                I18n.setLocale(Locale.forLanguageTag("en"));
            }
            reloadScene();
        });

        // Saved credentials
        CredentialsStore.Credentials saved = CredentialsStore.load();
        if (saved != null && !saved.username.isBlank()) {
            txtStoreId.setText(saved.storeId);
            txtUsername.setText(saved.username);
            txtPassword.setText(saved.password);
            chkRememberMe.setSelected(true);
        } else {
            detectStoreId();
        }

        boolean hasSaved = CredentialsStore.exists();
        lnkClearSaved.setVisible(hasSaved);
        lnkClearSaved.setManaged(hasSaved);

        // Version
        lblVersion.setText("v1.0.0");

        // Connection check
        checkConnection();
    }

    private void checkConnection() {
        lblConnDot.getStyleClass().removeAll("online", "offline");
        lblConnStatus.setText(I18n.get("login.connection.checking"));
        lblConnDot.setStyle("-fx-text-fill: #94a3b8;");

        ApiClient.getInstance().getAsync("/actuator/health", JsonNode.class)
                .thenAccept(node -> Platform.runLater(() -> {
                    boolean up = node != null && "UP".equalsIgnoreCase(node.path("status").asText());
                    if (up) {
                        lblConnDot.getStyleClass().add("online");
                        lblConnDot.setStyle("-fx-text-fill: #10b981;");
                        lblConnStatus.setText(I18n.get("login.connection.online"));
                    } else {
                        markOffline();
                    }
                }))
                .exceptionally(ex -> {
                    Platform.runLater(this::markOffline);
                    return null;
                });
    }

    private void markOffline() {
        lblConnDot.getStyleClass().removeAll("online", "offline");
        lblConnDot.getStyleClass().add("offline");
        lblConnDot.setStyle("-fx-text-fill: #ef4444;");
        lblConnStatus.setText(I18n.get("login.connection.offline"));
    }

    @FXML
    private void handleRetryConnection() {
        checkConnection();
    }

    @FXML
    public void handleOpenServerConfig() {
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("⚙️ إعداد الاتصال بالخادم الرئيسي");
        dialog.setHeaderText(null);

        Stage owner = btnLogin != null && btnLogin.getScene() != null
                ? (Stage) btnLogin.getScene().getWindow() : null;
        if (owner != null) dialog.initOwner(owner);

        ButtonType btnSaveType = new ButtonType("حفظ واعتماد", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnSaveType, ButtonType.CANCEL);

        VBox content = new VBox(12);
        content.setPadding(new Insets(16, 20, 16, 20));
        content.setPrefWidth(440);

        Label lblHelp = new Label("لربط هذا الجهاز بالحاسوب الرئيسي، أدخل عنوان IP الخاص به:\n(مثال: 192.168.1.50 أو localhost:8085)");
        lblHelp.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
        lblHelp.setWrapText(true);

        TextField txtServer = new TextField(ApiClient.getInstance().getBaseUrl());
        txtServer.setPromptText("http://192.168.1.50:8085");
        txtServer.setStyle("-fx-font-size: 13px; -fx-padding: 8;");

        Label lblTestResult = new Label();
        lblTestResult.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold;");

        Button btnTest = new Button("🔍 فحص الاتصال الآن");
        btnTest.setStyle("-fx-background-color: #E0F2FE; -fx-text-fill: #0369A1; -fx-font-weight: bold; -fx-padding: 6 14; -fx-background-radius: 6; -fx-cursor: hand;");
        btnTest.setOnAction(e -> {
            String testUrl = ApiClient.normalizeUrl(txtServer.getText().trim());
            lblTestResult.setText("جاري الفحص...");
            lblTestResult.setStyle("-fx-text-fill: #F59E0B;");

            new Thread(() -> {
                boolean ok = false;
                try {
                    java.net.http.HttpClient client = java.net.http.HttpClient.newBuilder()
                            .connectTimeout(java.time.Duration.ofSeconds(3)).build();
                    java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder()
                            .uri(java.net.URI.create(testUrl + "/actuator/health"))
                            .timeout(java.time.Duration.ofSeconds(3)).GET().build();
                    java.net.http.HttpResponse<String> resp = client.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
                    ok = resp.statusCode() == 200;
                } catch (Exception ignored) {}
                final boolean success = ok;
                Platform.runLater(() -> {
                    if (success) {
                        lblTestResult.setText("✅ الاتصال بالخادم ناجح ومستقر!");
                        lblTestResult.setStyle("-fx-text-fill: #10B981;");
                    } else {
                        lblTestResult.setText("❌ تعذر الاتصال بهذا العنوان. تأكد من تشغيل الخادم والـ IP.");
                        lblTestResult.setStyle("-fx-text-fill: #EF4444;");
                    }
                });
            }).start();
        });

        Button btnDefault = new Button("استعادة الافتراضي (localhost)");
        btnDefault.setStyle("-fx-background-color: #F1F5F9; -fx-text-fill: #64748B; -fx-font-size: 11px; -fx-padding: 4 10; -fx-background-radius: 6; -fx-cursor: hand;");
        btnDefault.setOnAction(e -> txtServer.setText("http://localhost:8085"));

        HBox btnBox = new HBox(10, btnTest, btnDefault);
        btnBox.setAlignment(Pos.CENTER_LEFT);

        content.getChildren().addAll(lblHelp, txtServer, btnBox, lblTestResult);
        dialog.getDialogPane().setContent(content);
        ThemeManager.styleDialog(dialog);
        RtlUtil.applyRtl(content);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == btnSaveType) {
                return txtServer.getText().trim();
            }
            return null;
        });

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(newUrl -> {
            try {
                ApiClient.getInstance().saveServerUrl(newUrl);
                checkConnection();
                detectStoreId();
            } catch (Exception ex) {
                showError("فشل حفظ إعداد الخادم: " + ex.getMessage());
            }
        });
    }

    private void detectStoreId() {
        ApiClient.getInstance().getAsync("/api/v1/setup/status", JsonNode.class)
                .thenAccept(node -> {
                    if (node != null && node.has("storeId") && !node.get("storeId").isNull()) {
                        Platform.runLater(() -> {
                            if (txtStoreId.getText().isBlank()) {
                                txtStoreId.setText(node.get("storeId").asText());
                            }
                        });
                    }
                }).exceptionally(ex -> null);
    }

    @FXML
    private void handleThemeToggle() {
        ThemeManager.toggleTheme();
        btnThemeToggle.setText(I18n.get("topbar.theme"));
    }

    @FXML
    private void handleClearSaved() {
        CredentialsStore.clear();
        lnkClearSaved.setVisible(false);
        lnkClearSaved.setManaged(false);
        chkRememberMe.setSelected(false);
        txtUsername.clear();
        txtPassword.clear();
        lblError.setVisible(false);
        lblError.setManaged(false);
    }

    @FXML
    private void handleLogin() {
        String storeId = txtStoreId.getText().trim();
        String username = txtUsername.getText().trim();
        String password = txtPassword.getText();

        if (username.isEmpty() || password.isEmpty()) {
            showError("يرجى إدخال اسم المستخدم وكلمة المرور");
            return;
        }

        setLoading(true);

        Map<String, String> body = new HashMap<>();
        body.put("username", username);
        body.put("password", password);
        if (!storeId.isEmpty()) {
            body.put("storeId", storeId);
        }

        final String finalStoreId = storeId;
        ApiClient.getInstance().postAsync("/api/v1/auth/login", body, JsonNode.class)
                .thenAccept(res -> Platform.runLater(() -> processLoginSuccess(finalStoreId, username, password, res)))
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        setLoading(false);
                        String errorMsg = "فشل تسجيل الدخول: ";
                        String exMsg = ex != null ? ex.getMessage() : "";
                        if (exMsg.contains("401")) {
                            errorMsg += "اسم المستخدم أو كلمة المرور غير صحيحة";
                        } else if (exMsg.contains("ConnectException")) {
                            errorMsg += "تعذر الاتصال بالخادم. يرجى التأكد من تشغيل الخادم واضغط إعادة المحاولة";
                        } else {
                            errorMsg += "يرجى التحقق من صحة البيانات المدخلة وحالة الخادم";
                        }
                        showError(errorMsg);
                    });
                    return null;
                });
    }

    private void processLoginSuccess(String storeId, String username, String password, JsonNode res) {
        setLoading(false);
        try {
            String token = res.path("accessToken").asText();
            JsonNode userNode = res.path("user");

            String fullName = userNode.has("fullName") ? userNode.get("fullName").asText()
                            : (res.has("fullName") ? res.get("fullName").asText() : username);
            String userId = userNode.has("id") ? userNode.get("id").asText()
                          : (res.has("userId") ? res.get("userId").asText() : null);
            String actualStoreId = userNode.has("storeId") && !userNode.get("storeId").isNull() ? userNode.get("storeId").asText()
                                 : (!storeId.isBlank() ? storeId : null);

            Set<String> roles = new HashSet<>();
            JsonNode rolesNode = userNode.has("roles") ? userNode.get("roles") : res.path("roles");
            if (rolesNode.isArray()) {
                rolesNode.forEach(r -> roles.add(r.asText()));
            }

            Set<String> perms = new HashSet<>();
            JsonNode permsNode = userNode.has("permissions") ? userNode.get("permissions") : res.path("permissions");
            if (permsNode.isArray()) {
                permsNode.forEach(p -> perms.add(p.asText()));
            }

            if (roles.contains("OWNER") || roles.contains("ROLE_OWNER") || roles.contains("ROLE_ADMIN") || roles.contains("ADMIN") || roles.contains("MANAGER") || roles.contains("ROLE_MANAGER")) {
                perms.add("ALL");
                perms.add("SETTINGS_VIEW");
                perms.add("SETTINGS_UPDATE");
                perms.add("CREDIT_RATE_SETTINGS");
            }

            UserSession session = UserSession.getInstance();
            if (actualStoreId != null) {
                try {
                    session.setStoreId(UUID.fromString(actualStoreId));
                } catch (Exception ignored) {}
            }
            session.setUsername(username);
            session.setFullName(fullName);
            session.setAccessToken(token);
            if (userId != null) {
                try {
                    session.setUserId(UUID.fromString(userId));
                } catch (Exception ignored) {}
            }
            session.setRoles(roles);
            session.setPermissions(perms);

            if (chkRememberMe.isSelected()) {
                try {
                    CredentialsStore.save(actualStoreId != null ? actualStoreId : "", username, password);
                } catch (Exception e) {
                    log.warn("Failed to save credentials: {}", e.getMessage());
                }
            } else {
                CredentialsStore.clear();
            }

            LicenseGuard.start();
            navigateToMain();
        } catch (Exception e) {
            log.error("Failed to parse login response: {}", e.getMessage(), e);
            showError("خطأ في معالجة استجابة تسجيل الدخول");
        }
    }

    @FXML
    public void handleOpenRegistration() {
        try {
            Stage stage = (Stage) btnLogin.getScene().getWindow();
            ResourceBundle bundle = ResourceBundle.getBundle("i18n.messages", I18n.getLocale());
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/registration.fxml"), bundle);
            Parent root = loader.load();

            Scene scene = new Scene(root, 1000, 720);
            ThemeManager.registerScene(scene);
            I18n.applyOrientation(scene);

            DesktopApp.setAppIcon(stage);
            stage.setTitle("إنشاء حساب متجر جديد — ElectroMeuble Pro");
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (Exception e) {
            log.error("Failed to open registration: {}", e.getMessage(), e);
        }
    }

    @FXML
    public void handleOpenActivation() {
        Stage stage = (Stage) btnLogin.getScene().getWindow();
        com.electrofurniture.desktop.ui.license.LicenseActivationDialog.show(stage);
    }

    @FXML
    public void handleOpenForgotPassword() {
        Stage stage = (Stage) btnLogin.getScene().getWindow();
        ForgotPasswordDialog.show(stage);
        CredentialsStore.Credentials saved = CredentialsStore.load();
        if (saved != null && !saved.username.isBlank()) {
            txtStoreId.setText(saved.storeId != null ? saved.storeId : "");
            txtUsername.setText(saved.username);
            txtPassword.setText(saved.password);
            chkRememberMe.setSelected(true);
        }
    }

    private void navigateToMain() {
        try {
            Stage stage = (Stage) btnLogin.getScene().getWindow();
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
            stage.show();
        } catch (Exception e) {
            log.error("Failed to open main layout: {}", e.getMessage(), e);
            showError("Error loading application: " + e.getMessage());
        }
    }

    private void reloadScene() {
        try {
            Stage stage = (Stage) btnLogin.getScene().getWindow();
            ResourceBundle bundle = ResourceBundle.getBundle("i18n.messages", I18n.getLocale());
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"), bundle);
            Parent root = loader.load();

            Scene scene = new Scene(root, stage.getScene().getWidth(), stage.getScene().getHeight());
            ThemeManager.registerScene(scene);
            I18n.applyOrientation(scene);

            stage.setScene(scene);
        } catch (Exception e) {
            log.error("Failed to reload login scene: {}", e.getMessage());
        }
    }

    private void setLoading(boolean loading) {
        progressIndicator.setVisible(loading);
        progressIndicator.setManaged(loading);
        btnLogin.setDisable(loading);
        txtUsername.setDisable(loading);
        txtPassword.setDisable(loading);
        txtStoreId.setDisable(loading);
        chkRememberMe.setDisable(loading);
        if (loading) lblError.setVisible(false);
    }

    private void showError(String msg) {
        lblError.setText(msg);
        lblError.setVisible(true);
        lblError.setManaged(true);
    }
}