package com.electrofurniture.desktop.ui.settings;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.embed.swing.SwingFXUtils;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.electrofurniture.desktop.core.auth.UserSession;
import com.electrofurniture.desktop.core.hardware.PosHardwareSettings;
import com.electrofurniture.desktop.core.print.InvoicePrintService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.net.URI;
import java.nio.file.Files;
import java.util.Base64;
import java.math.RoundingMode;

public class SettingsViewController {

    private static final Logger log = LoggerFactory.getLogger(SettingsViewController.class);

    // ══════════════════════════════════════════════════════════
    // CONNECTION STATUS CONTROLS
    // ══════════════════════════════════════════════════════════
    @FXML private HBox boxConnectionStatus;
    @FXML private Label lblConnectionDot;
    @FXML private Label lblConnectionStatus;
    @FXML private ProgressIndicator progressLoading;
    @FXML private Button btnRetryConnection;

    // ══════════════════════════════════════════════════════════
    // CREDIT & CCP CONTROLS
    // ══════════════════════════════════════════════════════════
    @FXML private Tab tabCreditSettings;
    @FXML private TextField txtRate3m;
    @FXML private ComboBox<String> cbCalculationRule;
    @FXML private Button btnRecalculateRates;
    @FXML private TextField txtRate6m;
    @FXML private TextField txtRate12m;
    @FXML private TextField txtRate24m;
    @FXML private Label lblRatesPreview;
    @FXML private TextField txtMinDownPayment;
    @FXML private TextField txtReminderDays;

    @FXML private TextField txtCcpAccount;
    @FXML private TextField txtCcpKey;
    @FXML private TextField txtCcpHolder;
    @FXML private TextField txtCcpRip;

    // ══════════════════════════════════════════════════════════
    // STORE & INVOICE CONTROLS
    // ══════════════════════════════════════════════════════════
    @FXML private ImageView imgStoreLogo;
    @FXML private Label lblNoLogoPlaceholder;
    @FXML private Label lblLogoStatus;
    @FXML private Button btnBrowseLogo;
    @FXML private Button btnRemoveLogo;

    @FXML private TextField txtStoreName;
    @FXML private TextField txtStoreManager;
    @FXML private TextField txtStorePhone;
    @FXML private TextField txtStoreAddress;
    @FXML private TextField txtStoreRc;
    @FXML private TextField txtStoreTaxId;
    @FXML private TextField txtStoreNis;
    @FXML private TextField txtStoreAi;
    @FXML private TextField txtStoreBankDetails;

    @FXML private Button btnPreviewSampleInvoice;
    @FXML private Button btnPreviewSampleThermal;
    @FXML private Button btnOpenVisualEditor;

    private String currentLogoDataUri = null;
    private final Map<String, Object> currentStoreSettingsMap = new HashMap<>();

    @FXML private TextField txtCurrency;
    @FXML private TextField txtCurrencySymbol;
    @FXML private TextField txtInvoicePrefix;
    @FXML private TextField txtDefaultVatRate;
    @FXML private TextField txtReturnWindowDays;

    @FXML private TextField txtInstallmentInterestRate;
    @FXML private TextField txtDefaultWarrantyMonths;

    @FXML private CheckBox chkAllowNegativeStock;
    @FXML private TextField txtLowStockThreshold;

    @FXML private TextArea txtReceiptHeader;
    @FXML private TextArea txtReceiptFooter;

    // ══════════════════════════════════════════════════════════
    // PRINTER CONTROLS
    // ══════════════════════════════════════════════════════════
    @FXML private ComboBox<String> cmbPrinters;
    @FXML private ComboBox<String> cmbPrinterType;
    @FXML private RadioButton rbPrinterLocal;
    @FXML private RadioButton rbPrinterNetwork;
    @FXML private ToggleGroup printerConnGroup;
    @FXML private HBox boxNetworkPrinter;
    @FXML private TextField txtPrinterIp;
    @FXML private TextField txtPrinterPort;
    @FXML private CheckBox chkAutoPrintOnSale;
    @FXML private CheckBox chkCutPaper;
    @FXML private CheckBox chkOpenCashDrawer;
    @FXML private TextField txtPrintCopies;
    @FXML private Label lblPrintTestStatus;

    // ══════════════════════════════════════════════════════════
    // BARCODE SCANNER CONTROLS
    // ══════════════════════════════════════════════════════════
    @FXML private RadioButton rbScannerUsb;
    @FXML private RadioButton rbScannerWifi;
    @FXML private ToggleGroup scannerConnGroup;
    @FXML private VBox boxUsbScannerOptions;
    @FXML private RadioButton rbUsbHid;
    @FXML private RadioButton rbUsbCom;
    @FXML private RadioButton rbUsbAdb;
    @FXML private ToggleGroup scannerUsbTypeGroup;
    @FXML private HBox boxUsbComConfig;
    @FXML private HBox boxUsbAdbConfig;
    @FXML private ComboBox<String> cmbComPort;
    @FXML private ComboBox<Integer> cmbBaudRate;
    @FXML private VBox boxWifiScannerOptions;
    @FXML private CheckBox chkWifiScannerServer;
    @FXML private TextField txtWifiScannerPort;
    @FXML private Label lblWifiScannerUrl;
    @FXML private TextField txtScannerIp;
    @FXML private TextField txtScannerPort;
    @FXML private CheckBox chkAutoAddToCart;
    @FXML private CheckBox chkBeepOnScan;
    @FXML private ComboBox<String> cmbScannerSuffix;
    @FXML private TextField txtScannerPrefix;
    @FXML private TextField txtBarcodeTestInput;
    @FXML private Label lblBarcodeTestCode;
    @FXML private Label lblBarcodeTestDetails;

    @FXML private TextField txtSyncIntervalMinutes;
    @FXML private CheckBox chkAutoBackup;

    @FXML private Label lblStatus;
    @FXML private Label lblLastUpdateCheck;
    @FXML private Label lblJavaVersion;
    @FXML private Label lblJavaFxVersion;
    @FXML private Label lblServerStatus;

    @FXML private ImageView imgPairingQr;
    @FXML private Label lblQrPlaceholder;
    @FXML private Label lblPairingCode;
    @FXML private Label lblPairingExpiry;
    @FXML private TextField txtServerLanUrl;
    @FXML private RadioButton rbModeWifi;
    @FXML private RadioButton rbModeUsb;
    @FXML private ToggleGroup connectionModeGroup;
    @FXML private Button btnEnableUsbReverse;

    private String currentPairingCode = "123456";
    private String currentLanHostUrl = "http://10.146.254.241:8085";

    @FXML private TableView<DeviceItem> tblPairedDevices;
    @FXML private TableColumn<DeviceItem, String> colDeviceName;
    @FXML private TableColumn<DeviceItem, String> colDeviceModel;
    @FXML private TableColumn<DeviceItem, String> colDeviceUser;
    @FXML private TableColumn<DeviceItem, String> colDeviceLastSeen;
    @FXML private TableColumn<DeviceItem, String> colDeviceStatus;
    @FXML private TableColumn<DeviceItem, Void> colDeviceAction;

    @FXML
    public void initialize() {
        setupCreditSettings();
        loadSettings();
        initHardwareSettings();
        populateAboutInfo();
        setupDevicesTable();
        loadDevices();
    }

    private void setupCreditSettings() {
        if (cbCalculationRule != null) {
            cbCalculationRule.getItems().setAll("PROGRESSIVE", "LINEAR", "MANUAL");
            cbCalculationRule.setConverter(new StringConverter<>() {
                @Override
                public String toString(String object) {
                    if (object == null) return "";
                    return switch (object) {
                        case "LINEAR" -> "تناسبي خطي (Linear Proportional)";
                        case "MANUAL" -> "يدوي مخصص (Manual Custom)";
                        default -> "تصاعدي مخفف (Progressive Curve)";
                    };
                }
                @Override
                public String fromString(String string) { return string; }
            });
            cbCalculationRule.setValue("PROGRESSIVE");
            cbCalculationRule.valueProperty().addListener((obs, oldV, newV) -> handleRecalculateRates());
        }

        if (txtRate3m != null) {
            txtRate3m.textProperty().addListener((obs, oldV, newV) -> handleRecalculateRates());
        }

        // Enforce role and permissions: only Admin / Owner can edit credit rate settings
        UserSession session = UserSession.getInstance();
        boolean canManageCreditRates = session.hasPermission("CREDIT_RATE_SETTINGS") 
                || session.hasPermission("SETTINGS_UPDATE") 
                || session.getRoles().contains("ROLE_OWNER") 
                || session.getRoles().contains("OWNER");

        if (!canManageCreditRates) {
            if (txtRate3m != null) txtRate3m.setDisable(true);
            if (cbCalculationRule != null) cbCalculationRule.setDisable(true);
            if (btnRecalculateRates != null) btnRecalculateRates.setDisable(true);
            if (txtRate6m != null) txtRate6m.setDisable(true);
            if (txtRate12m != null) txtRate12m.setDisable(true);
            if (txtRate24m != null) txtRate24m.setDisable(true);
            if (txtMinDownPayment != null) txtMinDownPayment.setDisable(true);
            if (txtReminderDays != null) txtReminderDays.setDisable(true);
            if (txtCcpAccount != null) txtCcpAccount.setDisable(true);
            if (txtCcpKey != null) txtCcpKey.setDisable(true);
            if (txtCcpHolder != null) txtCcpHolder.setDisable(true);
            if (txtCcpRip != null) txtCcpRip.setDisable(true);
        }
    }

    @FXML
    public void handleRecalculateRates() {
        if (txtRate3m == null) return;
        try {
            String rule = cbCalculationRule != null && cbCalculationRule.getValue() != null 
                    ? cbCalculationRule.getValue() : "PROGRESSIVE";
            BigDecimal r3 = safeDecimal(txtRate3m);
            if (r3.compareTo(BigDecimal.ZERO) <= 0) {
                r3 = new BigDecimal("5.00");
            }

            BigDecimal r6, r12, r24;
            if ("LINEAR".equals(rule)) {
                // Linear: 6m = 2x, 12m = 4x, 24m = 8x
                r6 = r3.multiply(new BigDecimal("2.0")).setScale(2, RoundingMode.HALF_UP);
                r12 = r3.multiply(new BigDecimal("4.0")).setScale(2, RoundingMode.HALF_UP);
                r24 = r3.multiply(new BigDecimal("8.0")).setScale(2, RoundingMode.HALF_UP);
                if (txtRate6m != null) txtRate6m.setText(r6.toString());
                if (txtRate12m != null) txtRate12m.setText(r12.toString());
                if (txtRate24m != null) txtRate24m.setText(r24.toString());
            } else if ("PROGRESSIVE".equals(rule)) {
                // Progressive curve: 6m = 1.6x, 12m = 3.0x, 24m = 5.0x
                r6 = r3.multiply(new BigDecimal("1.6")).setScale(2, RoundingMode.HALF_UP);
                r12 = r3.multiply(new BigDecimal("3.0")).setScale(2, RoundingMode.HALF_UP);
                r24 = r3.multiply(new BigDecimal("5.0")).setScale(2, RoundingMode.HALF_UP);
                if (txtRate6m != null) txtRate6m.setText(r6.toString());
                if (txtRate12m != null) txtRate12m.setText(r12.toString());
                if (txtRate24m != null) txtRate24m.setText(r24.toString());
            } else {
                r6 = safeDecimal(txtRate6m);
                r12 = safeDecimal(txtRate12m);
                r24 = safeDecimal(txtRate24m);
            }

            updateRatesPreview(r3, r6, r12, r24);
        } catch (Exception e) {
            log.warn("Rate calculation error: {}", e.getMessage());
        }
    }

    private void updateRatesPreview(BigDecimal r3, BigDecimal r6, BigDecimal r12, BigDecimal r24) {
        if (lblRatesPreview == null) return;
        BigDecimal base = new BigDecimal("100000");
        BigDecimal t3 = base.add(base.multiply(r3).divide(new BigDecimal("100"), 0, RoundingMode.HALF_UP));
        BigDecimal t6 = base.add(base.multiply(r6).divide(new BigDecimal("100"), 0, RoundingMode.HALF_UP));
        BigDecimal t12 = base.add(base.multiply(r12).divide(new BigDecimal("100"), 0, RoundingMode.HALF_UP));
        BigDecimal t24 = base.add(base.multiply(r24).divide(new BigDecimal("100"), 0, RoundingMode.HALF_UP));

        lblRatesPreview.setText(String.format(
                "مثال: لسلعة قيمتها 100,000 دج -> 3 أشهر: +%s%% (%s دج) | 6 أشهر: +%s%% (%s دج) | 12 شهراً: +%s%% (%s دج) | 24 شهراً: +%s%% (%s دج)",
                r3, t3, r6, t6, r12, t12, r24, t24
        ));
    }

    @FXML
    public void loadSettings() {
        if (progressLoading != null) {
            progressLoading.setVisible(true);
            progressLoading.setManaged(true);
        }
        if (btnRetryConnection != null) {
            btnRetryConnection.setVisible(false);
            btnRetryConnection.setManaged(false);
        }
        if (lblConnectionDot != null) {
            lblConnectionDot.setStyle("-fx-text-fill: #F59E0B; -fx-font-size: 13px;");
        }
        if (lblConnectionStatus != null) {
            lblConnectionStatus.setText("جاري الاتصال بالخادم...");
            lblConnectionStatus.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #B45309;");
        }

        ApiClient.getInstance().getAsync("/api/v1/store/me")
                .thenAccept(store -> Platform.runLater(() -> populateStore(store)))
                .exceptionally(ex -> { log.warn("loadStore: {}", ex.getMessage()); return null; });

        ApiClient.getInstance().getAsync("/api/v1/settings")
                .thenAccept(node -> Platform.runLater(() -> {
                    if (progressLoading != null) {
                        progressLoading.setVisible(false);
                        progressLoading.setManaged(false);
                    }
                    if (btnRetryConnection != null) {
                        btnRetryConnection.setVisible(false);
                        btnRetryConnection.setManaged(false);
                    }
                    if (lblConnectionDot != null) {
                        lblConnectionDot.setStyle("-fx-text-fill: #10B981; -fx-font-size: 13px;");
                    }
                    if (lblConnectionStatus != null) {
                        lblConnectionStatus.setText("متصل بالخادم المحلي (8085)");
                        lblConnectionStatus.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #065F46;");
                    }
                    populateSettings(node);
                }))
                .exceptionally(ex -> {
                    log.error("loadSettings: {}", ex.getMessage());
                    Platform.runLater(() -> {
                        if (progressLoading != null) {
                            progressLoading.setVisible(false);
                            progressLoading.setManaged(false);
                        }
                        if (btnRetryConnection != null) {
                            btnRetryConnection.setVisible(true);
                            btnRetryConnection.setManaged(true);
                        }
                        if (lblConnectionDot != null) {
                            lblConnectionDot.setStyle("-fx-text-fill: #EF4444; -fx-font-size: 13px;");
                        }
                        String exMsg = ex != null ? ex.getMessage() : "";
                        if (exMsg.contains("401") || exMsg.contains("403") || !com.electrofurniture.desktop.core.auth.UserSession.getInstance().isAuthenticated()) {
                            if (lblConnectionStatus != null) {
                                lblConnectionStatus.setText("غير مصرح: يرجى تسجيل الدخول بحساب مسؤول");
                                lblConnectionStatus.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #991B1B;");
                            }
                            showStatus("فشل تحميل الإعدادات: غير مصرح بالوصول. يرجى تسجيل الدخول بحساب مسؤول.", false);
                        } else {
                            if (lblConnectionStatus != null) {
                                lblConnectionStatus.setText("تعذر الاتصال بالخادم (Backend غير متصل)");
                                lblConnectionStatus.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #991B1B;");
                            }
                            showStatus("فشل تحميل الإعدادات: تعذر الاتصال بـ Backend. تأكد من تشغيل الخادم واضغط إعادة المحاولة.", false);
                        }
                    });
                    return null;
                });
    }

    private void populateStore(JsonNode s) {
        if (s == null) return;
        if (txtStoreName    != null) txtStoreName.setText(s.path("name").asText(""));
        if (txtStorePhone   != null) txtStorePhone.setText(s.path("phone").asText(""));
        if (txtStoreAddress != null) txtStoreAddress.setText(s.path("address").asText(""));
        if (txtStoreTaxId   != null) txtStoreTaxId.setText(s.path("taxId").asText(""));

        String logo = s.path("logoUrl").asText("");
        currentLogoDataUri = (logo != null && !logo.isBlank()) ? logo : null;
        displayLogoPreview(currentLogoDataUri);

        JsonNode settingsNode = s.path("settings");
        if (settingsNode.isObject()) {
            currentStoreSettingsMap.clear();
            settingsNode.fields().forEachRemaining(entry -> {
                if (entry.getValue().isTextual()) {
                    currentStoreSettingsMap.put(entry.getKey(), entry.getValue().asText());
                } else if (entry.getValue().isNumber()) {
                    currentStoreSettingsMap.put(entry.getKey(), entry.getValue().numberValue());
                } else if (entry.getValue().isBoolean()) {
                    currentStoreSettingsMap.put(entry.getKey(), entry.getValue().asBoolean());
                }
            });

            if (txtStoreManager != null) txtStoreManager.setText(settingsNode.path("managerName").asText(""));
            if (txtStoreRc != null) txtStoreRc.setText(settingsNode.path("rc").asText(""));
            if (txtStoreNis != null) txtStoreNis.setText(settingsNode.path("nis").asText(""));
            if (txtStoreAi != null) txtStoreAi.setText(settingsNode.path("ai").asText(""));
            if (txtStoreBankDetails != null) txtStoreBankDetails.setText(settingsNode.path("bankDetails").asText(""));
            if (txtReceiptFooter != null && (txtReceiptFooter.getText() == null || txtReceiptFooter.getText().isBlank())) {
                txtReceiptFooter.setText(settingsNode.path("legalFooter").asText(""));
            }
        }
    }

    private void displayLogoPreview(String logoUri) {
        if (imgStoreLogo == null) return;
        if (logoUri == null || logoUri.isBlank()) {
            imgStoreLogo.setImage(null);
            if (lblNoLogoPlaceholder != null) lblNoLogoPlaceholder.setVisible(true);
            if (lblLogoStatus != null) lblLogoStatus.setText("يمكنك رفع شعار المؤسسة بصيغة PNG أو JPG (حتى 3 ميغابايت)");
            return;
        }
        try {
            Image img;
            if (logoUri.startsWith("data:")) {
                int commaIdx = logoUri.indexOf(',');
                if (commaIdx > 0) {
                    byte[] decoded = Base64.getDecoder().decode(logoUri.substring(commaIdx + 1));
                    img = new Image(new ByteArrayInputStream(decoded));
                } else {
                    img = new Image(logoUri);
                }
            } else {
                img = new Image(logoUri);
            }
            imgStoreLogo.setImage(img);
            if (lblNoLogoPlaceholder != null) lblNoLogoPlaceholder.setVisible(false);
            if (lblLogoStatus != null) lblLogoStatus.setText("تم تحميل الشعار المحفوظ بنجاح");
        } catch (Exception e) {
            log.warn("Failed to render logo: {}", e.getMessage());
            imgStoreLogo.setImage(null);
            if (lblNoLogoPlaceholder != null) lblNoLogoPlaceholder.setVisible(true);
            if (lblLogoStatus != null) lblLogoStatus.setText("تعذر عرض الشعار: " + e.getMessage());
        }
    }

    @FXML
    public void handleBrowseLogo() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("اختر شعار المؤسسة (PNG, JPG, WEBP)");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Image Files (*.png, *.jpg, *.jpeg, *.webp)", "*.png", "*.jpg", "*.jpeg", "*.webp"),
                new FileChooser.ExtensionFilter("PNG Images (*.png)", "*.png"),
                new FileChooser.ExtensionFilter("JPEG Images (*.jpg, *.jpeg)", "*.jpg", "*.jpeg")
        );
        Window window = btnBrowseLogo != null && btnBrowseLogo.getScene() != null ? btnBrowseLogo.getScene().getWindow() : null;
        File file = chooser.showOpenDialog(window);
        if (file != null) {
            try {
                long maxBytes = 3 * 1024 * 1024; // 3 MB
                if (file.length() > maxBytes) {
                    showStatus("❌ حجم ملف الشعار يتجاوز 3 ميغابايت. يرجى اختيار صورة أصغر.", false);
                    return;
                }
                byte[] bytes = Files.readAllBytes(file.toPath());
                String ext = file.getName().substring(file.getName().lastIndexOf('.') + 1).toLowerCase();
                String mime = switch (ext) {
                    case "png" -> "image/png";
                    case "jpg", "jpeg" -> "image/jpeg";
                    case "webp" -> "image/webp";
                    default -> "image/png";
                };
                currentLogoDataUri = "data:" + mime + ";base64," + Base64.getEncoder().encodeToString(bytes);
                displayLogoPreview(currentLogoDataUri);
                if (lblLogoStatus != null) {
                    lblLogoStatus.setText("تم اختيار الشعار: " + file.getName() + " (احفظ لتثبيته في قاعدة البيانات)");
                }
                showStatus("تم اختيار الشعار: " + file.getName() + ". لا تنسَ الضغط على 'حفظ الإعدادات' لتثبيته.", true);
            } catch (Exception e) {
                log.error("Failed to read logo file: {}", e.getMessage(), e);
                showStatus("❌ خطأ أثناء قراءة ملف الصورة: " + e.getMessage(), false);
            }
        }
    }

    @FXML
    public void handleRemoveLogo() {
        currentLogoDataUri = "";
        displayLogoPreview(null);
        if (lblLogoStatus != null) {
            lblLogoStatus.setText("تمت إزالة الشعار (احفظ لتطبيق التغيير)");
        }
        showStatus("تمت إزالة الشعار. اضغط على 'حفظ الإعدادات' لحفظ التغيير.", true);
    }

    private JsonNode buildCurrentStoreJsonNode() {
        ObjectMapper mapper = new ObjectMapper();
        ObjectNode storeNode = mapper.createObjectNode();
        storeNode.put("name", txtStoreName != null && !txtStoreName.getText().isBlank() ? txtStoreName.getText().trim() : "إلكترو أثاث برُو");
        storeNode.put("phone", safeStr(txtStorePhone));
        storeNode.put("address", safeStr(txtStoreAddress));
        storeNode.put("taxId", safeStr(txtStoreTaxId));
        if (currentLogoDataUri != null && !currentLogoDataUri.isBlank()) {
            storeNode.put("logoUrl", currentLogoDataUri);
        }
        ObjectNode settingsNode = mapper.createObjectNode();
        settingsNode.put("managerName", safeStr(txtStoreManager));
        settingsNode.put("rc", safeStr(txtStoreRc));
        settingsNode.put("nis", safeStr(txtStoreNis));
        settingsNode.put("ai", safeStr(txtStoreAi));
        settingsNode.put("bankDetails", safeStr(txtStoreBankDetails));
        settingsNode.put("legalFooter", safeStr(txtReceiptFooter));
        storeNode.set("settings", settingsNode);
        return storeNode;
    }

    @FXML
    public void handlePreviewSampleInvoice() {
        try {
            JsonNode storeNode = buildCurrentStoreJsonNode();
            InvoicePrintService.previewSampleA4(storeNode);
        } catch (Exception e) {
            log.error("Failed to preview sample invoice A4: {}", e.getMessage(), e);
            showStatus("❌ فشل فتح معاينة الفاتورة: " + e.getMessage(), false);
        }
    }

    @FXML
    public void handlePreviewSampleThermal() {
        try {
            JsonNode storeNode = buildCurrentStoreJsonNode();
            InvoicePrintService.previewSample80mm(storeNode);
        } catch (Exception e) {
            log.error("Failed to preview sample receipt 80mm: {}", e.getMessage(), e);
            showStatus("❌ فشل فتح معاينة التذكرة: " + e.getMessage(), false);
        }
    }

    @FXML
    public void handleOpenVisualEditor() {
        try {
            String baseUrl = ApiClient.getInstance().getBaseUrl();
            if (baseUrl == null || baseUrl.isBlank()) {
                baseUrl = "http://localhost:8085";
            }
            String token = UserSession.getInstance().getToken();
            String tokenParam = (token != null && !token.isBlank())
                    ? "?token=" + java.net.URLEncoder.encode(token, java.nio.charset.StandardCharsets.UTF_8)
                    : "";
            String editorUrl = baseUrl + "/invoice-editor.html" + tokenParam;
            if (java.awt.Desktop.isDesktopSupported() && java.awt.Desktop.getDesktop().isSupported(java.awt.Desktop.Action.BROWSE)) {
                java.awt.Desktop.getDesktop().browse(new URI(editorUrl));
            } else {
                showStatus("مصمم الفواتير متاح على الرابط: " + editorUrl, true);
            }
        } catch (Exception e) {
            log.error("Failed to open visual invoice editor: {}", e.getMessage(), e);
            showStatus("❌ تعذر فتح المصمم المرئي: " + e.getMessage(), false);
        }
    }

    private void populateSettings(JsonNode s) {
        if (s == null) return;
        setText(txtCurrency, s, "currency");
        setText(txtCurrencySymbol, s, "currencySymbol");
        setText(txtInvoicePrefix, s, "invoicePrefix");
        setText(txtDefaultVatRate, s, "defaultVatRate");
        setText(txtReturnWindowDays, s, "returnWindowDays");
        setText(txtInstallmentInterestRate, s, "installmentInterestRate");
        setText(txtDefaultWarrantyMonths, s, "defaultWarrantyMonths");
        setText(txtLowStockThreshold, s, "lowStockAlertThreshold");
        setText(txtSyncIntervalMinutes, s, "offlineSyncIntervalMinutes");

        // Duration rates & CCP populate
        setText(txtRate3m, s, "rate3m");
        setText(txtRate6m, s, "rate6m");
        setText(txtRate12m, s, "rate12m");
        setText(txtRate24m, s, "rate24m");
        if (cbCalculationRule != null && s.hasNonNull("installmentCalculationRule")) {
            cbCalculationRule.setValue(s.get("installmentCalculationRule").asText("PROGRESSIVE"));
        }
        setText(txtMinDownPayment, s, "minDownPaymentPercent");
        setText(txtReminderDays, s, "reminderDaysBeforeDue");

        setText(txtCcpAccount, s, "ccpAccountNumber");
        setText(txtCcpKey, s, "ccpKey");
        setText(txtCcpHolder, s, "ccpAccountHolder");
        setText(txtCcpRip, s, "ccpRip");

        // Refresh preview card
        updateRatesPreview(safeDecimal(txtRate3m), safeDecimal(txtRate6m), safeDecimal(txtRate12m), safeDecimal(txtRate24m));

        if (chkAllowNegativeStock != null)
            chkAllowNegativeStock.setSelected(s.path("allowNegativeStock").asBoolean(false));
        if (chkAutoBackup != null)
            chkAutoBackup.setSelected(s.path("autoBackupEnabled").asBoolean(false));
        if (txtReceiptHeader != null)
            txtReceiptHeader.setText(s.path("receiptHeader").asText(""));
        if (txtReceiptFooter != null)
            txtReceiptFooter.setText(s.path("receiptFooter").asText(""));
    }

    @FXML
    public void handleSave() {
        try {
            Map<String, Object> storeReq = new HashMap<>();
            storeReq.put("name", txtStoreName != null ? txtStoreName.getText().trim() : "");
            storeReq.put("phone", safeStr(txtStorePhone));
            storeReq.put("address", safeStr(txtStoreAddress));
            storeReq.put("taxId", safeStr(txtStoreTaxId));
            if (currentLogoDataUri != null) {
                storeReq.put("logoUrl", currentLogoDataUri);
            }

            Map<String, Object> storeSettings = new HashMap<>(currentStoreSettingsMap);
            storeSettings.put("managerName", safeStr(txtStoreManager));
            storeSettings.put("rc", safeStr(txtStoreRc));
            storeSettings.put("nis", safeStr(txtStoreNis));
            storeSettings.put("ai", safeStr(txtStoreAi));
            storeSettings.put("bankDetails", safeStr(txtStoreBankDetails));
            storeSettings.put("legalFooter", safeStr(txtReceiptFooter));
            storeReq.put("settings", storeSettings);

            ApiClient.getInstance().putAsync("/api/v1/store/me", storeReq, JsonNode.class)
                    .exceptionally(ex -> { log.warn("store update: {}", ex.getMessage()); return null; });

            Map<String, Object> s = new HashMap<>();
            s.put("currency", safeStr(txtCurrency));
            s.put("currencySymbol", safeStr(txtCurrencySymbol));
            s.put("invoicePrefix", safeStr(txtInvoicePrefix));
            s.put("defaultVatRate", safeDecimal(txtDefaultVatRate));
            s.put("returnWindowDays", safeInt(txtReturnWindowDays));
            s.put("installmentInterestRate", safeDecimal(txtInstallmentInterestRate));
            s.put("defaultWarrantyMonths", safeInt(txtDefaultWarrantyMonths));
            s.put("lowStockAlertThreshold", safeInt(txtLowStockThreshold));
            s.put("offlineSyncIntervalMinutes", safeInt(txtSyncIntervalMinutes));
            s.put("allowNegativeStock", chkAllowNegativeStock != null && chkAllowNegativeStock.isSelected());
            s.put("autoBackupEnabled", chkAutoBackup != null && chkAutoBackup.isSelected());
            s.put("receiptHeader", safeStr(txtReceiptHeader));
            s.put("receiptFooter", safeStr(txtReceiptFooter));

            // Credit rates and CCP
            s.put("rate3m", safeDecimal(txtRate3m));
            s.put("rate6m", safeDecimal(txtRate6m));
            s.put("rate12m", safeDecimal(txtRate12m));
            s.put("rate24m", safeDecimal(txtRate24m));
            s.put("installmentCalculationRule", cbCalculationRule != null && cbCalculationRule.getValue() != null ? cbCalculationRule.getValue() : "PROGRESSIVE");
            s.put("minDownPaymentPercent", safeDecimal(txtMinDownPayment));
            s.put("reminderDaysBeforeDue", safeInt(txtReminderDays));

            s.put("ccpAccountNumber", safeStr(txtCcpAccount));
            s.put("ccpKey", safeStr(txtCcpKey));
            s.put("ccpAccountHolder", safeStr(txtCcpHolder));
            s.put("ccpRip", safeStr(txtCcpRip));

            // Save local workstation hardware settings (Printer & Barcode Scanner)
            saveHardwareSettings();

            ApiClient.getInstance().putAsync("/api/v1/settings", s, JsonNode.class)
                    .thenAccept(res -> Platform.runLater(() -> showStatus("✅ تم حفظ إعدادات النظام والتقسيط وCCP بنجاح", true)))
                    .exceptionally(ex -> {
                        Platform.runLater(() -> showStatus("❌ فشل الحفظ: " + ex.getMessage(), false));
                        return null;
                    });
        } catch (Exception e) {
            showStatus("❌ خطأ: " + e.getMessage(), false);
        }
    }

    @FXML
    public void handleReset() {
        loadSettings();
        initHardwareSettings();
        showStatus("تم استرجاع الإعدادات من الخادم والنظام", true);
    }

    private void showStatus(String msg, boolean success) {
        if (lblStatus == null) return;
        lblStatus.setText(msg);
        lblStatus.setStyle(success
                ? "-fx-text-fill: #10B981; -fx-font-size: 13px; -fx-font-weight: bold;"
                : "-fx-text-fill: #DC2626; -fx-font-size: 13px; -fx-font-weight: bold;");
    }

    private void setText(TextField tf, JsonNode s, String field) {
        if (tf == null || s == null || !s.hasNonNull(field)) return;
        tf.setText(s.get(field).asText(""));
    }

    private String safeStr(TextField tf) {
        return tf != null && tf.getText() != null ? tf.getText().trim() : "";
    }

    private String safeStr(TextArea ta) {
        return ta != null && ta.getText() != null ? ta.getText().trim() : "";
    }

    private BigDecimal safeDecimal(TextField tf) {
        if (tf == null || tf.getText() == null || tf.getText().isBlank()) return BigDecimal.ZERO;
        try { return new BigDecimal(tf.getText().trim()); } catch (Exception e) { return BigDecimal.ZERO; }
    }

    private int safeInt(TextField tf) {
        if (tf == null || tf.getText() == null || tf.getText().isBlank()) return 0;
        try { return Integer.parseInt(tf.getText().trim()); } catch (Exception e) { return 0; }
    }

    // ══════════════════════════════════════════════════════════
    // ABOUT TAB — Contact & Update
    // ══════════════════════════════════════════════════════════
    private static final String DEV_EMAIL   = "bouyihiredouane@gmail.com";
    private static final String DEV_PHONE   = "+213542562194";
    private static final String DEV_WHATSAPP = "213542562194";
    private static final String CURRENT_VERSION = "2.5.0";

    @FXML
    public void handleContactEmail() {
        openUri("mailto:" + DEV_EMAIL + "?subject=ElectroMeuble%20Pro%20-%20Support");
    }

    @FXML
    public void handleContactWhatsApp() {
        String msg = "السلام عليكم، أنا أستخدم ElectroMeuble Pro وأحتاج للمساعدة.";
        try {
            String url = "https://wa.me/" + DEV_WHATSAPP
                    + "?text=" + java.net.URLEncoder.encode(msg, java.nio.charset.StandardCharsets.UTF_8);
            openUri(url);
        } catch (Exception e) {
            showStatus("خطأ: " + e.getMessage(), false);
        }
    }

    @FXML
    public void handleContactPhone() {
        openUri("tel:" + DEV_PHONE);
    }

    private void openUri(String uri) {
        try {
            java.awt.Desktop.getDesktop().browse(java.net.URI.create(uri));
        } catch (Exception e) {
            showStatus("تعذر الفتح: " + e.getMessage(), false);
        }
    }

    @FXML
    public void handleCheckUpdates() {
        if (lblLastUpdateCheck != null)
            lblLastUpdateCheck.setText("🔄 جاري فحص التحديثات...");

        // Call licensing server for latest version
        try {
            java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
            java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI.create("http://localhost:9090/api/v1/updates/latest?productCode=ELECTRO_FURNITURE"))
                    .timeout(java.time.Duration.ofSeconds(5))
                    .GET()
                    .build();

            client.sendAsync(req, java.net.http.HttpResponse.BodyHandlers.ofString())
                    .thenAccept(res -> Platform.runLater(() -> {
                        if (res.statusCode() == 200) {
                            try {
                                com.fasterxml.jackson.databind.ObjectMapper om = new com.fasterxml.jackson.databind.ObjectMapper();
                                JsonNode data = om.readTree(res.body());
                                String latest = data.path("version").asText("?");
                                if (CURRENT_VERSION.equals(latest)) {
                                    lblLastUpdateCheck.setText("✅ أنت على آخر إصدار (" + CURRENT_VERSION + ")");
                                    showStatus("✅ لا توجد تحديثات جديدة", true);
                                } else {
                                    lblLastUpdateCheck.setText("🆕 يتوفر إصدار جديد: " + latest);
                                    showStatus("🆕 إصدار جديد متوفر: " + latest, true);
                                }
                            } catch (Exception e) {
                                lblLastUpdateCheck.setText("✅ أنت على الإصدار " + CURRENT_VERSION);
                                showStatus("✅ فحص مكتمل", true);
                            }
                        } else {
                            lblLastUpdateCheck.setText("⚠️ تعذر الاتصال بخادم التحديثات");
                            showStatus("⚠️ الخادم غير متاح حاليًا", false);
                        }
                    }))
                    .exceptionally(ex -> {
                        Platform.runLater(() -> {
                            lblLastUpdateCheck.setText("⚠️ الخادم غير متاح");
                            showStatus("⚠️ تعذر الاتصال — تحقق من الإنترنت", false);
                        });
                        return null;
                    });
        } catch (Exception e) {
            // Fallback: no internet check
            if (lblLastUpdateCheck != null)
                lblLastUpdateCheck.setText("✅ أنت على الإصدار " + CURRENT_VERSION);
            showStatus("✅ أنت تستخدم أحدث إصدار متاح محليًا", true);
        }
    }

    @FXML
    public void handleOpenLogs() {
        try {
            java.awt.Desktop.getDesktop().open(new java.io.File(System.getProperty("user.home")));
        } catch (Exception e) {
            showStatus("تعذر فتح المجلد", false);
        }
    }

    private void populateAboutInfo() {
        if (lblJavaVersion != null)
            lblJavaVersion.setText(System.getProperty("java.version"));
        if (lblJavaFxVersion != null)
            lblJavaFxVersion.setText(System.getProperty("javafx.version", "—"));

        if (lblServerStatus != null) {
            ApiClient.getInstance().getAsync("/actuator/health")
                    .thenAccept(node -> Platform.runLater(() -> {
                        String status = node != null ? node.path("status").asText("?") : "?";
                        boolean up = "UP".equals(status);
                        lblServerStatus.setText(up ? "✅ متصل" : "⚠️ " + status);
                        lblServerStatus.setStyle(up
                                ? "-fx-text-fill: #10B981; -fx-font-weight: bold; -fx-font-size: 12px;"
                                : "-fx-text-fill: #DC2626; -fx-font-weight: bold; -fx-font-size: 12px;");
                    }))
                    .exceptionally(ex -> {
                        Platform.runLater(() -> {
                            lblServerStatus.setText("❌ غير متصل");
                            lblServerStatus.setStyle("-fx-text-fill: #DC2626; -fx-font-weight: bold; -fx-font-size: 12px;");
                        });
                        return null;
                    });
        }
    }

    private void setupDevicesTable() {
        if (colDeviceName != null) {
            colDeviceName.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getName()));
        }
        if (colDeviceModel != null) {
            colDeviceModel.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getModel()));
        }
        if (colDeviceUser != null) {
            colDeviceUser.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getUser()));
        }
        if (colDeviceLastSeen != null) {
            colDeviceLastSeen.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getLastSeen()));
        }
        if (colDeviceStatus != null) {
            colDeviceStatus.setCellValueFactory(data -> {
                DeviceItem d = data.getValue();
                if (d.isRevoked()) return new SimpleStringProperty("❌ ملغى");
                if (d.isActive()) return new SimpleStringProperty("🟢 نشط");
                return new SimpleStringProperty("⚪ غير نشط");
            });
        }
        if (colDeviceAction != null) {
            colDeviceAction.setCellFactory(col -> new TableCell<>() {
                private final Button btnRevoke = new Button("إلغاء");
                {
                    btnRevoke.setStyle("-fx-background-color: #FEE2E2; -fx-text-fill: #DC2626; -fx-font-size: 11px; -fx-font-weight: bold; -fx-background-radius: 4; -fx-cursor: hand;");
                    btnRevoke.setOnAction(e -> {
                        DeviceItem item = getTableView().getItems().get(getIndex());
                        revokeDevice(item.getId());
                    });
                }
                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || getIndex() >= getTableView().getItems().size()) {
                        setGraphic(null);
                    } else {
                        DeviceItem d = getTableView().getItems().get(getIndex());
                        if (d.isRevoked()) {
                            btnRevoke.setDisable(true);
                            btnRevoke.setText("ملغى");
                        } else {
                            btnRevoke.setDisable(false);
                            btnRevoke.setText("إلغاء");
                        }
                        setGraphic(btnRevoke);
                    }
                }
            });
        }
    }

    @FXML
    public void handleModeChanged() {
        boolean isUsb = rbModeUsb != null && rbModeUsb.isSelected();
        if (btnEnableUsbReverse != null) {
            btnEnableUsbReverse.setVisible(isUsb);
            btnEnableUsbReverse.setManaged(isUsb);
        }
        String effectiveUrl = isUsb ? "http://127.0.0.1:8085" : currentLanHostUrl;
        if (txtServerLanUrl != null) txtServerLanUrl.setText(effectiveUrl);
        if (!currentPairingCode.isBlank()) {
            renderQrCode(effectiveUrl, currentPairingCode);
        }
        if (isUsb) {
            handleEnableUsbForwarding();
        }
    }

    @FXML
    public void handleEnableUsbForwarding() {
        new Thread(() -> {
            try {
                Process p = new ProcessBuilder("adb", "reverse", "tcp:8085", "tcp:8085").start();
                int exit = p.waitFor();
                Platform.runLater(() -> {
                    if (exit == 0) {
                        showStatus("✅ تم تفعيل اتصال كابل الـ USB (ADB) على المنفذ 8085", true);
                    } else {
                        showStatus("⚠️ تأكد من توصيل الهاتف بالـ USB وتفعيل تصحيح الأخطاء", false);
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> showStatus("تعذر تفعيل USB ADB: " + e.getMessage(), false));
            }
        }).start();
    }

    private void renderQrCode(String serverUrl, String code) {
        String qrPayload = String.format("{\"serverUrl\":\"%s\",\"code\":\"%s\"}", serverUrl, code);
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix bitMatrix = writer.encode(qrPayload, BarcodeFormat.QR_CODE, 220, 220);
            BufferedImage img = MatrixToImageWriter.toBufferedImage(bitMatrix);
            Image fxImg = SwingFXUtils.toFXImage(img, null);
            if (imgPairingQr != null) imgPairingQr.setImage(fxImg);
            if (lblQrPlaceholder != null) lblQrPlaceholder.setVisible(false);
        } catch (Exception ex) {
            log.error("Failed to generate QR code image", ex);
        }
    }

    @FXML
    public void handleGeneratePairingCode() {
        if (lblPairingExpiry != null) lblPairingExpiry.setText("جاري التوليد...");
        ApiClient.getInstance().postAsync("/api/v1/devices/pairing-code", Map.of(), JsonNode.class)
                .thenAccept(node -> Platform.runLater(() -> {
                    if (node == null) return;
                    currentPairingCode = node.path("pairingCode").asText("");
                    currentLanHostUrl = node.path("serverUrl").asText("http://10.146.254.241:8085");
                    
                    boolean isUsb = rbModeUsb != null && rbModeUsb.isSelected();
                    String effectiveUrl = isUsb ? "http://127.0.0.1:8085" : currentLanHostUrl;

                    if (lblPairingCode != null) lblPairingCode.setText(currentPairingCode);
                    if (txtServerLanUrl != null) txtServerLanUrl.setText(effectiveUrl);
                    if (lblPairingExpiry != null) lblPairingExpiry.setText("ينتهي الرمز خلال 5 دقائق");

                    renderQrCode(effectiveUrl, currentPairingCode);
                    if (isUsb) {
                        handleEnableUsbForwarding();
                    }
                }))
                .exceptionally(ex -> {
                    log.error("Failed to generate pairing code", ex);
                    Platform.runLater(() -> {
                        if (lblPairingExpiry != null) lblPairingExpiry.setText("فشل التوليد: " + ex.getMessage());
                    });
                    return null;
                });
    }

    @FXML
    public void loadDevices() {
        ApiClient.getInstance().getAsync("/api/v1/devices", JsonNode.class)
                .thenAccept(node -> Platform.runLater(() -> {
                    if (tblPairedDevices == null || node == null || !node.isArray()) return;
                    List<DeviceItem> items = new ArrayList<>();
                    for (JsonNode d : node) {
                        String id = d.path("id").asText("");
                        String name = d.path("deviceName").asText("هاتف أندرويد");
                        String model = d.path("model").asText(d.path("platform").asText("ANDROID"));
                        String user = d.path("userName").asText("—");
                        String lastSeen = d.path("lastSeen").asText("—");
                        boolean active = d.path("active").asBoolean(true);
                        boolean revoked = d.path("revoked").asBoolean(false);
                        items.add(new DeviceItem(id, name, model, user, lastSeen, active, revoked));
                    }
                    tblPairedDevices.setItems(FXCollections.observableArrayList(items));
                }))
                .exceptionally(ex -> {
                    log.warn("loadDevices failed: {}", ex.getMessage());
                    return null;
                });
    }

    private void revokeDevice(String deviceId) {
        if (deviceId == null || deviceId.isBlank()) return;
        ApiClient.getInstance().postAsync("/api/v1/devices/" + deviceId + "/revoke", Map.of(), JsonNode.class)
                .thenAccept(res -> Platform.runLater(this::loadDevices))
                .exceptionally(ex -> {
                    log.error("revokeDevice failed", ex);
                    return null;
                });
    }

    // ══════════════════════════════════════════════════════════
    // HARDWARE SETTINGS INITIALIZATION & PERSISTENCE
    // ══════════════════════════════════════════════════════════
    private void initHardwareSettings() {
        PosHardwareSettings hw = PosHardwareSettings.getInstance();

        // 1. Printer Initialization
        if (cmbPrinters != null) {
            handleRefreshPrinters();
        }
        if (cmbPrinterType != null) {
            cmbPrinterType.setItems(FXCollections.observableArrayList(
                    "طابعة إيصالات حرارية 80 ملم (Thermal 80mm)",
                    "طابعة إيصالات حرارية 58 ملم (Thermal 58mm)",
                    "طابعة فواتير قياسية (A4 / A5)"
            ));
            String pType = hw.getPrinterType();
            if ("THERMAL_58".equalsIgnoreCase(pType)) {
                cmbPrinterType.getSelectionModel().select(1);
            } else if ("STANDARD_A4".equalsIgnoreCase(pType)) {
                cmbPrinterType.getSelectionModel().select(2);
            } else {
                cmbPrinterType.getSelectionModel().select(0);
            }
        }

        boolean isNetworkPrinter = "NETWORK_LAN".equalsIgnoreCase(hw.getPrinterConnection());
        if (rbPrinterNetwork != null) rbPrinterNetwork.setSelected(isNetworkPrinter);
        if (rbPrinterLocal != null) rbPrinterLocal.setSelected(!isNetworkPrinter);
        if (boxNetworkPrinter != null) {
            boxNetworkPrinter.setVisible(isNetworkPrinter);
            boxNetworkPrinter.setManaged(isNetworkPrinter);
        }
        if (txtPrinterIp != null) txtPrinterIp.setText(hw.getNetworkPrinterIp());
        if (txtPrinterPort != null) txtPrinterPort.setText(String.valueOf(hw.getNetworkPrinterPort()));
        if (chkAutoPrintOnSale != null) chkAutoPrintOnSale.setSelected(hw.isAutoPrintOnSale());
        if (chkCutPaper != null) chkCutPaper.setSelected(hw.isAutoCutPaper());
        if (chkOpenCashDrawer != null) chkOpenCashDrawer.setSelected(hw.isOpenCashDrawer());
        if (txtPrintCopies != null) txtPrintCopies.setText(String.valueOf(hw.getPrintCopies()));

        // 2. Barcode Scanner Initialization
        boolean isWifiScanner = "WIFI_RECEIVER".equalsIgnoreCase(hw.getScannerConnectionMode())
                || "WIFI_IP".equalsIgnoreCase(hw.getScannerConnectionMode());
        if (rbScannerWifi != null) rbScannerWifi.setSelected(isWifiScanner);
        if (rbScannerUsb != null) rbScannerUsb.setSelected(!isWifiScanner);
        updateScannerViewMode(isWifiScanner);

        String scannerMode = hw.getScannerConnectionMode();
        if ("USB_COM".equalsIgnoreCase(scannerMode)) {
            if (rbUsbCom != null) rbUsbCom.setSelected(true);
        } else if ("USB_ADB".equalsIgnoreCase(scannerMode)) {
            if (rbUsbAdb != null) rbUsbAdb.setSelected(true);
        } else {
            if (rbUsbHid != null) rbUsbHid.setSelected(true);
        }
        updateScannerUsbSuboptions();

        if (cmbComPort != null) {
            List<String> ports = new ArrayList<>();
            for (int i = 1; i <= 16; i++) ports.add("COM" + i);
            cmbComPort.setItems(FXCollections.observableArrayList(ports));
            cmbComPort.setValue(hw.getScannerComPort());
        }
        if (cmbBaudRate != null) {
            cmbBaudRate.setItems(FXCollections.observableArrayList(9600, 19200, 38400, 57600, 115200));
            cmbBaudRate.setValue(hw.getScannerBaudRate());
        }

        if (chkWifiScannerServer != null) chkWifiScannerServer.setSelected(hw.isWifiScannerServerEnabled());
        if (txtWifiScannerPort != null) txtWifiScannerPort.setText(String.valueOf(hw.getWifiScannerPort()));
        if (lblWifiScannerUrl != null) {
            lblWifiScannerUrl.setText("عنوان استقبال الباركود: http://10.146.254.241:" + hw.getWifiScannerPort() + "/scan");
        }
        if (txtScannerIp != null) txtScannerIp.setText(hw.getNetworkScannerIp());
        if (txtScannerPort != null) txtScannerPort.setText(String.valueOf(hw.getNetworkScannerPort()));

        if (chkAutoAddToCart != null) chkAutoAddToCart.setSelected(hw.isAutoAddToCart());
        if (chkBeepOnScan != null) chkBeepOnScan.setSelected(hw.isBeepOnScan());
        if (txtScannerPrefix != null) txtScannerPrefix.setText(hw.getScannerPrefix());

        if (cmbScannerSuffix != null) {
            cmbScannerSuffix.setItems(FXCollections.observableArrayList(
                    "Enter (الافتراضي)",
                    "Tab",
                    "بدون لاحقة (None)"
            ));
            String suff = hw.getScannerSuffix();
            if ("TAB".equalsIgnoreCase(suff)) {
                cmbScannerSuffix.getSelectionModel().select(1);
            } else if ("NONE".equalsIgnoreCase(suff)) {
                cmbScannerSuffix.getSelectionModel().select(2);
            } else {
                cmbScannerSuffix.getSelectionModel().select(0);
            }
        }
    }

    private void saveHardwareSettings() {
        PosHardwareSettings hw = PosHardwareSettings.getInstance();

        // Printer
        if (cmbPrinters != null && cmbPrinters.getValue() != null) {
            hw.setPrinterName(cmbPrinters.getValue());
        }
        if (cmbPrinterType != null && cmbPrinterType.getSelectionModel() != null) {
            int sel = cmbPrinterType.getSelectionModel().getSelectedIndex();
            if (sel == 1) hw.setPrinterType("THERMAL_58");
            else if (sel == 2) hw.setPrinterType("STANDARD_A4");
            else hw.setPrinterType("THERMAL_80");
        }
        if (rbPrinterNetwork != null && rbPrinterNetwork.isSelected()) {
            hw.setPrinterConnection("NETWORK_LAN");
        } else {
            hw.setPrinterConnection("LOCAL_USB");
        }
        if (txtPrinterIp != null) hw.setNetworkPrinterIp(txtPrinterIp.getText().trim());
        if (txtPrinterPort != null) hw.setNetworkPrinterPort(safeInt(txtPrinterPort));
        if (chkAutoPrintOnSale != null) hw.setAutoPrintOnSale(chkAutoPrintOnSale.isSelected());
        if (chkCutPaper != null) hw.setAutoCutPaper(chkCutPaper.isSelected());
        if (chkOpenCashDrawer != null) hw.setOpenCashDrawer(chkOpenCashDrawer.isSelected());
        if (txtPrintCopies != null) hw.setPrintCopies(safeInt(txtPrintCopies));

        // Barcode Scanner
        if (rbScannerWifi != null && rbScannerWifi.isSelected()) {
            hw.setScannerConnectionMode("WIFI_RECEIVER");
        } else {
            if (rbUsbCom != null && rbUsbCom.isSelected()) {
                hw.setScannerConnectionMode("USB_COM");
            } else if (rbUsbAdb != null && rbUsbAdb.isSelected()) {
                hw.setScannerConnectionMode("USB_ADB");
            } else {
                hw.setScannerConnectionMode("USB_HID");
            }
        }
        if (cmbComPort != null && cmbComPort.getValue() != null) hw.setScannerComPort(cmbComPort.getValue());
        if (cmbBaudRate != null && cmbBaudRate.getValue() != null) hw.setScannerBaudRate(cmbBaudRate.getValue());
        if (chkWifiScannerServer != null) hw.setWifiScannerServerEnabled(chkWifiScannerServer.isSelected());
        if (txtWifiScannerPort != null) hw.setWifiScannerPort(safeInt(txtWifiScannerPort));
        if (txtScannerIp != null) hw.setNetworkScannerIp(txtScannerIp.getText().trim());
        if (txtScannerPort != null) hw.setNetworkScannerPort(safeInt(txtScannerPort));
        if (chkAutoAddToCart != null) hw.setAutoAddToCart(chkAutoAddToCart.isSelected());
        if (chkBeepOnScan != null) hw.setBeepOnScan(chkBeepOnScan.isSelected());
        if (txtScannerPrefix != null) hw.setScannerPrefix(safeStr(txtScannerPrefix));
        if (cmbScannerSuffix != null && cmbScannerSuffix.getSelectionModel() != null) {
            int sel = cmbScannerSuffix.getSelectionModel().getSelectedIndex();
            if (sel == 1) hw.setScannerSuffix("TAB");
            else if (sel == 2) hw.setScannerSuffix("NONE");
            else hw.setScannerSuffix("ENTER");
        }
    }

    // ══════════════════════════════════════════════════════════
    // PRINTER ACTIONS
    // ══════════════════════════════════════════════════════════
    @FXML
    public void handleRefreshPrinters() {
        PosHardwareSettings hw = PosHardwareSettings.getInstance();
        List<String> printers = hw.getAvailablePrinters();
        if (cmbPrinters != null) {
            cmbPrinters.setItems(FXCollections.observableArrayList(printers));
            String current = hw.getPrinterName();
            if (printers.contains(current)) {
                cmbPrinters.setValue(current);
            } else if (!printers.isEmpty()) {
                cmbPrinters.setValue(printers.get(0));
            }
        }
    }

    @FXML
    public void handlePrinterConnChanged() {
        boolean isNetwork = rbPrinterNetwork != null && rbPrinterNetwork.isSelected();
        if (boxNetworkPrinter != null) {
            boxNetworkPrinter.setVisible(isNetwork);
            boxNetworkPrinter.setManaged(isNetwork);
        }
    }

    @FXML
    public void handleTestNetworkPrinter() {
        String ip = txtPrinterIp != null ? txtPrinterIp.getText().trim() : "";
        int port = safeInt(txtPrinterPort);
        if (port <= 0) port = 9100;

        showStatus("🔄 جاري فحص الاتصال بطابعة الشبكة " + ip + ":" + port + "...", true);
        final int finalPort = port;
        new Thread(() -> {
            boolean ok = PosHardwareSettings.getInstance().testSocketConnection(ip, finalPort, 3000);
            Platform.runLater(() -> {
                if (ok) {
                    showStatus("✅ تم الاتصال بنجاح بطابعة الشبكة على المنفذ " + finalPort, true);
                    if (lblPrintTestStatus != null) {
                        lblPrintTestStatus.setText("✅ طابعة الشبكة متصلة وجاهزة للطباعة (" + ip + ":" + finalPort + ")");
                        lblPrintTestStatus.setStyle("-fx-text-fill: #10B981; -fx-font-weight: bold;");
                    }
                } else {
                    showStatus("❌ فشل الاتصال بطابعة الشبكة: تحقق من الـ IP وتشغيل الطابعة", false);
                    if (lblPrintTestStatus != null) {
                        lblPrintTestStatus.setText("❌ تعذر الوصول إلى " + ip + ":" + finalPort);
                        lblPrintTestStatus.setStyle("-fx-text-fill: #DC2626; -fx-font-weight: bold;");
                    }
                }
            });
        }).start();
    }

    @FXML
    public void handleTestPrint() {
        saveHardwareSettings();
        String store = safeStr(txtStoreName);
        String phone = safeStr(txtStorePhone);
        String addr = safeStr(txtStoreAddress);
        String header = safeStr(txtReceiptHeader);
        String footer = safeStr(txtReceiptFooter);

        if (lblPrintTestStatus != null) {
            lblPrintTestStatus.setText("🔄 جاري إرسال أمر الطباعة...");
            lblPrintTestStatus.setStyle("-fx-text-fill: #0284C7; -fx-font-weight: bold;");
        }

        new Thread(() -> {
            String result = PosHardwareSettings.getInstance().executeTestPrint(store, phone, addr, header, footer);
            Platform.runLater(() -> {
                boolean success = result.startsWith("✅");
                showStatus(result, success);
                if (lblPrintTestStatus != null) {
                    lblPrintTestStatus.setText(result);
                    lblPrintTestStatus.setStyle(success 
                            ? "-fx-text-fill: #10B981; -fx-font-weight: bold;" 
                            : "-fx-text-fill: #DC2626; -fx-font-weight: bold;");
                }
            });
        }).start();
    }

    // ══════════════════════════════════════════════════════════
    // BARCODE SCANNER ACTIONS
    // ══════════════════════════════════════════════════════════
    @FXML
    public void handleScannerConnModeChanged() {
        boolean isWifi = rbScannerWifi != null && rbScannerWifi.isSelected();
        updateScannerViewMode(isWifi);
    }

    private void updateScannerViewMode(boolean isWifi) {
        if (boxUsbScannerOptions != null) {
            boxUsbScannerOptions.setVisible(!isWifi);
            boxUsbScannerOptions.setManaged(!isWifi);
        }
        if (boxWifiScannerOptions != null) {
            boxWifiScannerOptions.setVisible(isWifi);
            boxWifiScannerOptions.setManaged(isWifi);
        }
    }

    @FXML
    public void handleScannerUsbTypeChanged() {
        updateScannerUsbSuboptions();
    }

    private void updateScannerUsbSuboptions() {
        boolean isCom = rbUsbCom != null && rbUsbCom.isSelected();
        boolean isAdb = rbUsbAdb != null && rbUsbAdb.isSelected();

        if (boxUsbComConfig != null) {
            boxUsbComConfig.setVisible(isCom);
            boxUsbComConfig.setManaged(isCom);
        }
        if (boxUsbAdbConfig != null) {
            boxUsbAdbConfig.setVisible(isAdb);
            boxUsbAdbConfig.setManaged(isAdb);
        }
    }

    @FXML
    public void handleTestNetworkScanner() {
        String ip = txtScannerIp != null ? txtScannerIp.getText().trim() : "";
        int port = safeInt(txtScannerPort);
        if (port <= 0) port = 9100;

        showStatus("🔄 جاري فحص اتصال القارئ اللاسلكي " + ip + ":" + port + "...", true);
        final int finalPort = port;
        new Thread(() -> {
            boolean ok = PosHardwareSettings.getInstance().testSocketConnection(ip, finalPort, 3000);
            Platform.runLater(() -> {
                if (ok) {
                    showStatus("✅ تم الاتصال بنجاح بماسح الباركود اللاسلكي", true);
                } else {
                    showStatus("❌ تعذر الاتصال بالماسح اللاسلكي (" + ip + ":" + finalPort + ")", false);
                }
            });
        }).start();
    }

    @FXML
    public void handleBarcodeTestScan() {
        if (txtBarcodeTestInput == null) return;
        String raw = txtBarcodeTestInput.getText() != null ? txtBarcodeTestInput.getText().trim() : "";
        if (raw.isEmpty()) return;

        if (chkBeepOnScan != null && chkBeepOnScan.isSelected()) {
            PosHardwareSettings.getInstance().playScanBeep();
        }

        String format = "Code-128 / Barcode عام";
        if (raw.matches("\\d{13}")) format = "EAN-13 (باركود دولي 13 رقم)";
        else if (raw.matches("\\d{8}")) format = "EAN-8 (باركود مختصر 8 أرقام)";
        else if (raw.matches("\\d{12}")) format = "UPC-A (باركود 12 رقم)";
        else if (raw.startsWith("{") || raw.contains("http")) format = "QR Code / 2D Matrix";

        if (lblBarcodeTestCode != null) {
            lblBarcodeTestCode.setText(raw);
        }
        if (lblBarcodeTestDetails != null) {
            lblBarcodeTestDetails.setText("الطول: " + raw.length() + " خانة | التنسيق: " + format + " | الحالة: مقروء بنجاح ✅");
        }

        txtBarcodeTestInput.clear();
        showStatus("✅ تم التعرف على الباركود: " + raw, true);
    }

    @FXML
    public void handleSimulateBarcodeScan() {
        long randomNum = 6110000000000L + (long)(Math.random() * 8999999999L);
        if (txtBarcodeTestInput != null) {
            txtBarcodeTestInput.setText(String.valueOf(randomNum));
            handleBarcodeTestScan();
        }
    }

    public static class DeviceItem {
        private final String id;
        private final String name;
        private final String model;
        private final String user;
        private final String lastSeen;
        private final boolean active;
        private final boolean revoked;

        public DeviceItem(String id, String name, String model, String user, String lastSeen, boolean active, boolean revoked) {
            this.id = id;
            this.name = name;
            this.model = model;
            this.user = user;
            this.lastSeen = lastSeen;
            this.active = active;
            this.revoked = revoked;
        }

        public String getId() { return id; }
        public String getName() { return name; }
        public String getModel() { return model; }
        public String getUser() { return user; }
        public String getLastSeen() { return lastSeen; }
        public boolean isActive() { return active; }
        public boolean isRevoked() { return revoked; }
    }
}