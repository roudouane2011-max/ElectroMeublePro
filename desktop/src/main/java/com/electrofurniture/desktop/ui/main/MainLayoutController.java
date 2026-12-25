package com.electrofurniture.desktop.ui.main;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.electrofurniture.desktop.core.auth.UserSession;
import com.electrofurniture.desktop.core.i18n.I18n;
import com.electrofurniture.desktop.core.i18n.RtlUtil;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import com.electrofurniture.desktop.core.licensing.DeviceFingerprint;
import com.electrofurniture.desktop.core.licensing.InstallationIdStore;
import com.electrofurniture.desktop.core.licensing.LicenseGuard;
import com.electrofurniture.desktop.core.licensing.LicenseState;
import com.electrofurniture.desktop.core.licensing.LicensingClient;
import javafx.stage.Modality;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import java.net.URI;
import java.awt.Desktop;

public class MainLayoutController {

    private static final Logger log = LoggerFactory.getLogger(MainLayoutController.class);

    @FXML private BorderPane rootBorderPane;
    @FXML private javafx.scene.control.ScrollPane sidebarScroll;
    @FXML private VBox sidebarBox;

    @FXML private HBox topHeaderBox;
    @FXML private Button btnWindowMinimize;
    @FXML private Button btnWindowMaximize;
    @FXML private Button btnWindowClose;
    private double xOffset = 0;
    private double yOffset = 0;

    @FXML private ImageView imgBrandLogo;
    // imgAvatar removed â€” user profile picture hidden
    @FXML private Label lblStoreName;
    @FXML private Label lblStoreTagline;
    @FXML private Label lblLicenseBadge;
    // lblManagerName removed â€” hidden in layout
    // lblManagerRole removed â€” hidden in layout
    @FXML private Label lblNotificationBadge;
    @FXML private TextField txtGlobalSearch;
    @FXML private Button btnDateFilter;
    @FXML private Button btnLanguageToggle;

    // 10 Vertical Navigation Items (Section 1)
    @FXML private Button btnNavDashboard;
    @FXML private Button btnNavPos;
    @FXML private Button btnNavProducts;
    @FXML private Button btnNavInventory;
    @FXML private Button btnNavWarehouses;
    @FXML private Button btnNavPromotions;
    @FXML private Button btnNavStockCount;
    @FXML private Button btnNavCustomers;
    @FXML private Button btnNavSales;
    @FXML private Button btnNavPurchases;
    @FXML private Button btnNavCredit;
    @FXML private Button btnNavReports;
    @FXML private Button btnNavDebts;
    @FXML private Button btnNavZakat;
    @FXML private Button btnNavBranches;
    @FXML private Button btnNavUsers;
    @FXML private Button btnNavSettings;

    @FXML private StackPane contentArea;

    private final Map<String, Node> viewCache = new HashMap<>();
    private Button currentActiveNav;
    private final List<String> currentAlerts = new ArrayList<>();

    public void initialize() {
        setupBrandAndUser();
        loadStoreName();
        applySidebarDirectionAndLabels();
        Platform.runLater(this::initWindowControls);
        loadNotificationAlerts();

        navigateToFirstAuthorizedView();

        LicenseGuard.addListener(state -> Platform.runLater(() -> applyLicenseState(state)));
        LicenseGuard.start();
    }

    private void setupBrandAndUser() {
        try {
            var logoStream = getClass().getResourceAsStream("/images/logo.png");
            if (logoStream != null && imgBrandLogo != null) {
                imgBrandLogo.setImage(new Image(logoStream));
            }
        } catch (Exception e) {
            log.warn("Could not load logo: {}", e.getMessage());
        }

        // Avatar loading removed â€” user profile picture hidden

        // User name/role widget removed â€” owner info appears in store name
    }

    private void initWindowControls() {
        Stage stage = getStage();
        if (stage != null) {
            com.electrofurniture.desktop.DesktopApp.setAppIcon(stage);
            stage.setTitle("");
        }
        if (topHeaderBox != null) {
            topHeaderBox.setOnMousePressed(event -> {
                Stage st = getStage();
                if (st != null && !st.isMaximized()) {
                    xOffset = st.getX() - event.getScreenX();
                    yOffset = st.getY() - event.getScreenY();
                }
            });
            topHeaderBox.setOnMouseDragged(event -> {
                Stage st = getStage();
                if (st != null && !st.isMaximized()) {
                    st.setX(event.getScreenX() + xOffset);
                    st.setY(event.getScreenY() + yOffset);
                }
            });
            topHeaderBox.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2) {
                    handleWindowMaximize();
                }
            });
        }
    }

    @FXML
    public void handleWindowMinimize() {
        Stage stage = getStage();
        if (stage != null) stage.setIconified(true);
    }

    @FXML
    public void handleWindowMaximize() {
        Stage stage = getStage();
        if (stage != null) {
            boolean max = !stage.isMaximized();
            stage.setMaximized(max);
            if (btnWindowMaximize != null) {
                btnWindowMaximize.setText(max ? "â" : "â–¡");
            }
        }
    }

    @FXML
    public void handleWindowClose() {
        Stage stage = getStage();
        if (stage != null) {
            stage.close();
        }
    }

    private Stage getStage() {
        if (rootBorderPane != null && rootBorderPane.getScene() != null) {
            return (Stage) rootBorderPane.getScene().getWindow();
        }
        return null;
    }

    private void applySidebarDirectionAndLabels() {
        boolean rtl = I18n.isRtl();
        Pos alignment = Pos.CENTER_LEFT; // JavaFX flips this in RTL

        javafx.scene.Node sidebarNode = sidebarScroll != null ? sidebarScroll : sidebarBox;
        if (rootBorderPane != null && sidebarNode != null) {
            rootBorderPane.setRight(null);
            rootBorderPane.setLeft(sidebarNode);
            if (sidebarBox != null) {
                if (rtl) {
                    sidebarBox.getStyleClass().remove("baytkum-sidebar-left");
                    if (!sidebarBox.getStyleClass().contains("baytkum-sidebar-right")) {
                        sidebarBox.getStyleClass().add("baytkum-sidebar-right");
                    }
                } else {
                    sidebarBox.getStyleClass().remove("baytkum-sidebar-right");
                    if (!sidebarBox.getStyleClass().contains("baytkum-sidebar-left")) {
                        sidebarBox.getStyleClass().add("baytkum-sidebar-left");
                    }
                }
            }
        }

        if (rtl) {
            if (btnLanguageToggle != null) btnLanguageToggle.setText("ðŸŒ AR");
            if (btnNavDashboard != null) btnNavDashboard.setText("ðŸ   Ù„ÙˆØ­Ø© Ø§Ù„ØªØ­ÙƒÙ…");
            if (btnNavPos != null) btnNavPos.setText("âš¡  Ù†Ù‚Ø·Ø© Ø§Ù„Ø¨ÙŠØ¹");
            if (btnNavProducts != null) btnNavProducts.setText("ðŸ›‹  Ø§Ù„Ù…Ù†ØªØ¬Ø§Øª");
            if (btnNavInventory != null) btnNavInventory.setText("ðŸ“¦  Ø§Ù„Ù…Ø®Ø²ÙˆÙ†");
            if (btnNavWarehouses != null) btnNavWarehouses.setText("ðŸ¢  Ø§Ù„Ù…Ø³ØªÙˆØ¯Ø¹Ø§Øª");
            if (btnNavStockCount != null) btnNavStockCount.setText("ðŸ“‹  Ø§Ù„Ø¬Ø±Ø¯ Ø§Ù„Ù…Ø®Ø²Ù†ÙŠ");
            if (btnNavCustomers != null) btnNavCustomers.setText("ðŸ‘¥  Ø§Ù„Ø¹Ù…Ù„Ø§Ø¡");
            if (btnNavSales != null) btnNavSales.setText("ðŸ›  Ø§Ù„Ù…Ø¨ÙŠØ¹Ø§Øª");
            if (btnNavPurchases != null) btnNavPurchases.setText("ðŸšš  Ø§Ù„Ù…Ø´ØªØ±ÙŠØ§Øª");
            if (btnNavCredit != null) btnNavCredit.setText("ðŸ’³  Ø§Ù„ØªÙ‚Ø³ÙŠØ· / Ø§Ù„Ø§Ø¦ØªÙ…Ø§Ù†");
            if (btnNavReports != null) btnNavReports.setText("ðŸ“Š  Ø§Ù„ØªÙ‚Ø§Ø±ÙŠØ±");
            if (btnNavDebts != null) btnNavDebts.setText("âš–  Ø³Ø¬Ù„ Ø§Ù„Ø¯ÙŠÙˆÙ†");
            if (btnNavZakat != null) btnNavZakat.setText("ðŸª™  Ø­Ø§Ø³Ø¨Ø© Ø§Ù„Ø²ÙƒØ§Ø©");
            if (btnNavBranches != null) btnNavBranches.setText("ðŸ¬  Ø§Ù„ÙØ±ÙˆØ¹");
            if (btnNavUsers != null) btnNavUsers.setText("ðŸ‘¤  Ø§Ù„Ù…ÙˆØ¸ÙÙŠÙ† ÙˆØ§Ù„ØµÙ„Ø§Ø­ÙŠØ§Øª");
            if (btnNavSettings != null) btnNavSettings.setText("âš™  Ø§Ù„Ø¥Ø¹Ø¯Ø§Ø¯Ø§Øª");
            if (btnDateFilter != null) btnDateFilter.setText("ðŸ“… Ø§Ù„ÙŠÙˆÙ… â–¼");
            if (txtGlobalSearch != null) txtGlobalSearch.setPromptText("Ø§Ù„Ø¨Ø­Ø« Ø¹Ù† Ù…Ù†ØªØ¬Ø§ØªØŒ Ø·Ù„Ø¨Ø§ØªØŒ Ø¹Ù…Ù„Ø§Ø¡...");
            if (lblStoreTagline != null) lblStoreTagline.setText("Ø§Ù„Ø£Ø«Ø§Ø« ÙˆØ§Ù„Ø£Ø¬Ù‡Ø²Ø© Ø§Ù„ÙƒÙ‡Ø±ÙˆÙ…Ù†Ø²Ù„ÙŠØ©");
        } else {
            if (btnLanguageToggle != null) btnLanguageToggle.setText("ðŸŒ FR");
            if (btnNavDashboard != null) btnNavDashboard.setText("ðŸ   Tableau de bord");
            if (btnNavPos != null) btnNavPos.setText("âš¡  Point de vente");
            if (btnNavProducts != null) btnNavProducts.setText("ðŸ›‹  Produits");
            if (btnNavInventory != null) btnNavInventory.setText("ðŸ“¦  Stock");
            if (btnNavWarehouses != null) btnNavWarehouses.setText("ðŸ¢  EntrepÃ´ts");
            if (btnNavStockCount != null) btnNavStockCount.setText("ðŸ“‹  Inventaire");
            if (btnNavCustomers != null) btnNavCustomers.setText("ðŸ‘¥  Clients");
            if (btnNavSales != null) btnNavSales.setText("ðŸ›  Ventes");
            if (btnNavPurchases != null) btnNavPurchases.setText("ðŸšš  Achats");
            if (btnNavCredit != null) btnNavCredit.setText("ðŸ’³  CrÃ©dit / FacilitÃ©s");
            if (btnNavReports != null) btnNavReports.setText("ðŸ“Š  Rapports");
            if (btnNavDebts != null) btnNavDebts.setText("âš–  CrÃ©ances & Dettes");
            if (btnNavZakat != null) btnNavZakat.setText("ðŸª™  Calculateur Zakat");
            if (btnNavBranches != null) btnNavBranches.setText("ðŸ¬  Succursales");
            if (btnNavUsers != null) btnNavUsers.setText("ðŸ‘¤  Utilisateurs");
            if (btnNavSettings != null) btnNavSettings.setText("âš™  ParamÃ¨tres");
            if (btnDateFilter != null) btnDateFilter.setText("ðŸ“… Aujourd'hui â–¼");
            if (txtGlobalSearch != null) txtGlobalSearch.setPromptText("Rechercher produits, commandes, clients...");
            if (lblStoreTagline != null) lblStoreTagline.setText("Meubles et Ã‰lectromÃ©nager");
        }

        // Update alignment of buttons
        Button[] buttons = {
                btnNavDashboard, btnNavPos, btnNavProducts, btnNavInventory,
                btnNavWarehouses, btnNavPromotions, btnNavStockCount, btnNavCustomers, btnNavSales,
                btnNavPurchases, btnNavCredit, btnNavReports, btnNavDebts,
                btnNavZakat, btnNavBranches, btnNavUsers, btnNavSettings
        };
        for (Button btn : buttons) {
            if (btn != null) {
                btn.setAlignment(alignment);
            }
        }

        // Role and page-based sidebar screen visibility
        UserSession session = UserSession.getInstance();
        boolean isOwnerOrAdmin = session.getRoles().contains("ROLE_OWNER") 
                || session.getRoles().contains("OWNER") 
                || session.getRoles().contains("ROLE_ADMIN") 
                || session.getRoles().contains("ADMIN")
                || session.getPermissions().contains("ALL");

        if (isOwnerOrAdmin) {
            setNavVisibility(btnNavDashboard, true);
            setNavVisibility(btnNavPos, true);
            setNavVisibility(btnNavProducts, true);
            setNavVisibility(btnNavInventory, true);
            setNavVisibility(btnNavWarehouses, true);
            setNavVisibility(btnNavPromotions, true);
            setNavVisibility(btnNavStockCount, true);
            setNavVisibility(btnNavCustomers, true);
            setNavVisibility(btnNavSales, true);
            setNavVisibility(btnNavPurchases, true);
            setNavVisibility(btnNavCredit, true);
            setNavVisibility(btnNavReports, true);
            setNavVisibility(btnNavDebts, true);
            setNavVisibility(btnNavZakat, true);
            setNavVisibility(btnNavUsers, true);
            setNavVisibility(btnNavSettings, true);
        } else {
            setNavVisibility(btnNavDashboard, hasPageAccess(session, "PAGE_DASHBOARD", "REPORT_VIEW", "DASHBOARD_VIEW"));
            setNavVisibility(btnNavPos, hasPageAccess(session, "PAGE_POS", "SALE_CREATE", "POS_VIEW"));
            setNavVisibility(btnNavProducts, hasPageAccess(session, "PAGE_PRODUCTS", "PRODUCT_VIEW", "PRODUCT_MANAGE"));
            setNavVisibility(btnNavInventory, hasPageAccess(session, "PAGE_INVENTORY", "STOCK_VIEW", "STOCK_MANAGE"));
            setNavVisibility(btnNavWarehouses, hasPageAccess(session, "PAGE_WAREHOUSES", "STOCK_MANAGE", "WAREHOUSE_VIEW"));
            setNavVisibility(btnNavPromotions, hasPageAccess(session, "PAGE_PRODUCTS", "PRODUCT_VIEW"));
            setNavVisibility(btnNavStockCount, hasPageAccess(session, "PAGE_STOCK_COUNT", "STOCK_COUNT_VIEW", "STOCK_MANAGE"));
            setNavVisibility(btnNavCustomers, hasPageAccess(session, "PAGE_CUSTOMERS", "CUSTOMER_VIEW", "CUSTOMER_MANAGE"));
            setNavVisibility(btnNavSales, hasPageAccess(session, "PAGE_SALES", "SALE_VIEW", "SALE_MANAGE"));
            setNavVisibility(btnNavPurchases, hasPageAccess(session, "PAGE_PURCHASES", "PURCHASE_VIEW", "PURCHASE_MANAGE"));
            setNavVisibility(btnNavCredit, hasPageAccess(session, "PAGE_CREDIT", "CREDIT_VIEW", "CREDIT_CREATE"));
            setNavVisibility(btnNavReports, hasPageAccess(session, "PAGE_REPORTS", "REPORT_VIEW", "REPORT_FINANCIAL"));
            setNavVisibility(btnNavDebts, hasPageAccess(session, "PAGE_DEBTS", "DEBT_VIEW", "CREDIT_VIEW"));
            setNavVisibility(btnNavZakat, hasPageAccess(session, "PAGE_ZAKAT", "REPORT_VIEW"));
            setNavVisibility(btnNavUsers, hasPageAccess(session, "PAGE_USERS", "USER_MANAGE"));
            setNavVisibility(btnNavSettings, hasPageAccess(session, "PAGE_SETTINGS", "SETTINGS_VIEW", "SETTINGS_UPDATE"));
        }

        // Hide Branches completely as per single-store retail architecture
        setNavVisibility(btnNavBranches, false);
    }

    private boolean hasPageAccess(UserSession session, String pageCode, String... fallbackPerms) {
        if (session == null) return false;
        if (session.getRoles().contains("ROLE_OWNER") || session.getRoles().contains("OWNER")
                || session.getRoles().contains("ROLE_ADMIN") || session.getRoles().contains("ADMIN")
                || session.getPermissions().contains("ALL")) {
            return true;
        }
        if (session.getPermissions().contains(pageCode)) {
            return true;
        }
        if (fallbackPerms != null) {
            for (String fallback : fallbackPerms) {
                if (session.getPermissions().contains(fallback)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void navigateToFirstAuthorizedView() {
        if (btnNavDashboard != null && btnNavDashboard.isVisible()) {
            showOverview();
        } else if (btnNavPos != null && btnNavPos.isVisible()) {
            showPos();
        } else if (btnNavCredit != null && btnNavCredit.isVisible()) {
            showCredit();
        } else if (btnNavSales != null && btnNavSales.isVisible()) {
            showOrders();
        } else if (btnNavProducts != null && btnNavProducts.isVisible()) {
            showProducts();
        } else if (btnNavCustomers != null && btnNavCustomers.isVisible()) {
            showCustomers();
        } else if (btnNavInventory != null && btnNavInventory.isVisible()) {
            showInventory();
        } else if (btnNavStockCount != null && btnNavStockCount.isVisible()) {
            showStockCount();
        } else if (btnNavPurchases != null && btnNavPurchases.isVisible()) {
            showPurchases();
        } else if (btnNavReports != null && btnNavReports.isVisible()) {
            showReports();
        } else if (btnNavDebts != null && btnNavDebts.isVisible()) {
            showDebts();
        } else if (btnNavZakat != null && btnNavZakat.isVisible()) {
            showZakat();
        } else if (btnNavUsers != null && btnNavUsers.isVisible()) {
            showUsers();
        } else if (btnNavSettings != null && btnNavSettings.isVisible()) {
            showSettings();
        } else {
            showOverview();
        }
    }

    private void setNavVisibility(Button btn, boolean visible) {
        if (btn != null) {
            btn.setVisible(visible);
            btn.setManaged(visible);
        }
    }

    @FXML
    public void showOverview() {
        setActiveNav(btnNavDashboard);
        loadView("/fxml/overview.fxml");
    }

    @FXML
    public void showPos() {
        setActiveNav(btnNavPos);
        loadView("/fxml/pos.fxml");
    }

    @FXML
    public void showProducts() {
        setActiveNav(btnNavProducts);
        loadView("/fxml/products.fxml");
    }

    @FXML
    public void showInventory() {
        setActiveNav(btnNavInventory);
        loadView("/fxml/inventory.fxml");
    }

    @FXML
    public void showCustomers() {
        setActiveNav(btnNavCustomers);
        loadView("/fxml/customers.fxml");
    }

    @FXML
    public void showOrders() {
        setActiveNav(btnNavSales);
        loadView("/fxml/orders.fxml");
    }

    @FXML
    public void showPurchases() {
        setActiveNav(btnNavPurchases);
        loadView("/fxml/purchases.fxml");
    }

    @FXML
    public void showCredit() {
        setActiveNav(btnNavCredit);
        loadView("/fxml/credit_installments.fxml");
    }

    @FXML
    public void showReports() {
        setActiveNav(btnNavReports);
        loadView("/fxml/reports.fxml");
    }

    @FXML
    public void showSettings() {
        setActiveNav(btnNavSettings);
        loadView("/fxml/settings.fxml");
    }

    @FXML
    public void handleLanguageToggle() {
        if (I18n.isRtl()) {
            I18n.setLocale(Locale.FRENCH);
        } else {
            I18n.setLocale(Locale.forLanguageTag("ar"));
        }

        applySidebarDirectionAndLabels();

        if (rootBorderPane != null && rootBorderPane.getScene() != null) {
            I18n.applyOrientation(rootBorderPane.getScene());
        }

        viewCache.clear();
        if (currentActiveNav != null) {
            currentActiveNav.fire();
        }
    }



    private void setActiveNav(Button btn) {
        Button[] buttons = {
                btnNavDashboard, btnNavPos, btnNavProducts, btnNavInventory,
                btnNavWarehouses, btnNavPromotions, btnNavStockCount, btnNavCustomers, btnNavSales,
                btnNavPurchases, btnNavCredit, btnNavReports, btnNavDebts,
                btnNavZakat, btnNavBranches, btnNavUsers, btnNavSettings
        };
        for (Button b : buttons) {
            if (b != null) {
                b.getStyleClass().remove("sidebar-nav-btn-active");
            }
        }

        currentActiveNav = btn;
        if (btn != null && !btn.getStyleClass().contains("sidebar-nav-btn-active")) {
            btn.getStyleClass().add("sidebar-nav-btn-active");
        }
    }

    private void loadView(String fxmlPath) {
        if (LicenseState.get().getMode() == LicenseState.Mode.EXPIRED && !fxmlPath.contains("settings")) {
            showLicenseDialog(true);
            return;
        }
        try {
            Node view = viewCache.get(fxmlPath);
            if (view == null) {
                ResourceBundle bundle = ResourceBundle.getBundle("i18n.messages", I18n.getLocale());
                FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath), bundle);
                view = loader.load();
                viewCache.put(fxmlPath, view);
            }
            if (contentArea != null) {
                final Node loadedView = view;
                contentArea.getChildren().setAll(loadedView);
                Platform.runLater(() -> RtlUtil.applyRtl(loadedView));
            }
        } catch (Exception e) {
            log.error("Failed to load view {}: {}", fxmlPath, e.getMessage(), e);
        }
    }

    /**
     * Fetch store name from /api/v1/store/me and display it in the brand area.
     * The store name is set once by the owner during first-time setup.
     */
    private void loadStoreName() {
        if (lblStoreName == null) return;
        ApiClient.getInstance().getAsync("/api/v1/store/me")
                .thenAccept(node -> javafx.application.Platform.runLater(() -> {
                    if (node == null) return;
                    String storeName = node.path("name").asText("").trim();
                    if (storeName.isEmpty()) {
                        UserSession session = UserSession.getInstance();
                        storeName = (session.getStoreName() != null && !session.getStoreName().isBlank())
                                ? session.getStoreName()
                                : (session.getFullName() != null && !session.getFullName().isBlank()
                                        ? session.getFullName() : "ElectroMeublePro");
                    }
                    lblStoreName.setText(storeName);
                    if (lblStoreTagline != null) {
                        lblStoreTagline.setText("Ù„Ù„Ø¨ÙŠØ¹ Ø¨Ø§Ù„Ø¬Ù…Ù„Ø© ÙˆØ§Ù„ØªØ¬Ø²Ø¦Ø©");
                    }
                    log.info("Store name loaded: {}", storeName);
                }))
                .exceptionally(ex -> {
                    log.warn("Could not load store name: {}", ex.getMessage());
                    Platform.runLater(() -> {
                        UserSession session = UserSession.getInstance();
                        String fallback = (session != null && session.getStoreName() != null && !session.getStoreName().isBlank())
                                ? session.getStoreName() : "ElectroMeublePro";
                        lblStoreName.setText(fallback);
                    });
                    return null;
                });
    }

    private void loadNotificationAlerts() {
        if (lblNotificationBadge == null) return;
        ApiClient.getInstance().getAsync("/api/v1/stock/low")
                .thenAccept(node -> Platform.runLater(() -> {
                    currentAlerts.clear();
                    if (node != null && node.isArray() && !node.isEmpty()) {
                        int count = node.size();
                        for (var item : node) {
                            String pName = item.path("productName").asText(item.path("productId").asText("Ù…Ù†ØªØ¬"));
                            int qty = item.path("quantityOnHand").asInt(0);
                            currentAlerts.add("âš ï¸ " + pName + " â€” Ø§Ù„ÙƒÙ…ÙŠØ© Ø§Ù„Ù…ØªØ¨Ù‚ÙŠØ©: " + qty);
                        }
                        lblNotificationBadge.setText(String.valueOf(count));
                        lblNotificationBadge.setVisible(true);
                    } else {
                        lblNotificationBadge.setText("0");
                        lblNotificationBadge.setVisible(false);
                    }
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        if (lblNotificationBadge != null) {
                            lblNotificationBadge.setVisible(false);
                        }
                    });
                    return null;
                });
    }

    @FXML
    public void handleNotificationsClick() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Ø§Ù„ØªÙ†Ø¨ÙŠÙ‡Ø§Øª ÙˆØ§Ù„Ø¥Ø´Ø¹Ø§Ø±Ø§Øª");
        alert.setHeaderText("Ù…Ø±ÙƒØ² Ø§Ù„ØªÙ†Ø¨ÙŠÙ‡Ø§Øª â€” Ø¨ÙŠØªÙƒÙ… Ù„Ù„Ø£Ø«Ø§Ø« ÙˆØ§Ù„Ø£Ø¬Ù‡Ø²Ø©");
        if (currentAlerts.isEmpty()) {
            alert.setContentText("Ù„Ø§ ØªÙˆØ¬Ø¯ ØªÙ†Ø¨ÙŠÙ‡Ø§Øª Ø¬Ø¯ÙŠØ¯Ø© ÙÙŠ Ø§Ù„ÙˆÙ‚Øª Ø§Ù„Ø­Ø§Ù„ÙŠ.\nØ¬Ù…ÙŠØ¹ Ù…Ø³ØªÙˆÙŠØ§Øª Ø§Ù„Ù…Ø®Ø²ÙˆÙ† ÙˆØ§Ù„Ø£Ù‚Ø³Ø§Ø· Ø¨Ø­Ø§Ù„Ø© Ù…Ù…ØªØ§Ø²Ø©.");
        } else {
            StringBuilder sb = new StringBuilder("ØªÙ†Ø¨ÙŠÙ‡Ø§Øª Ø§Ù„Ù…Ø®Ø²ÙˆÙ† Ø§Ù„Ù…Ù†Ø®ÙØ¶:\n\n");
            for (String a : currentAlerts) {
                sb.append(a).append("\n");
            }
            alert.setContentText(sb.toString());
        }
        ThemeManager.styleDialog(alert);
        alert.showAndWait();
    }

    @FXML
    public void handleDateFilterClick() {
        if (btnDateFilter == null) return;
        ContextMenu menu = new ContextMenu();
        String[] options = {
            "ðŸ“… Ø§Ù„ÙŠÙˆÙ…",
            "ðŸ“… Ù‡Ø°Ø§ Ø§Ù„Ø£Ø³Ø¨ÙˆØ¹",
            "ðŸ“… Ù‡Ø°Ø§ Ø§Ù„Ø´Ù‡Ø±",
            "ðŸ“… Ù‡Ø°Ø§ Ø§Ù„Ø¹Ø§Ù…",
            "ðŸ“… Ø¬Ù…ÙŠØ¹ Ø§Ù„ÙØªØ±Ø§Øª"
        };
        for (String opt : options) {
            MenuItem item = new MenuItem(opt);
            item.setOnAction(e -> {
                btnDateFilter.setText(opt + " â–¼");
                log.info("Date filter changed to: {}", opt);
            });
            menu.getItems().add(item);
        }
        menu.show(btnDateFilter, javafx.geometry.Side.BOTTOM, 0, 4);
    }

    @FXML
    public void showZakat() {
        setActiveNav(btnNavZakat);
        loadView("/fxml/zakat.fxml");
    }

    @FXML
    public void showDebts() {
        setActiveNav(btnNavDebts);
        loadView("/fxml/debts.fxml");
    }

    @FXML
    public void showBranches() {
        setActiveNav(btnNavBranches);
        loadView("/fxml/branches.fxml");
    }

    @FXML
    public void showUsers() {
        setActiveNav(btnNavUsers);
        loadView("/fxml/users.fxml");
    }

    @FXML
    public void showStockCount() {
        setActiveNav(btnNavStockCount);
        loadView("/fxml/stock_count.fxml");
    }

    @FXML
    public void showWarehouses() {
        setActiveNav(btnNavWarehouses);
        loadView("/fxml/warehouses.fxml");
    }

    @FXML
    public void showPromotions() {
        setActiveNav(btnNavPromotions);
        loadView("/fxml/promotions.fxml");
    }

    // ==========================================
    // LICENSING ENFORCEMENT & DIALOG
    // ==========================================
    @FXML
    public void handleLicenseBadgeClick() {
        showLicenseDialog(false);
    }

    private void applyLicenseState(LicenseState state) {
        if (lblLicenseBadge == null) return;
        lblLicenseBadge.setVisible(true);
        if (state.getMode() == LicenseState.Mode.TRIAL) {
            long days = state.getDaysRemaining();
            lblLicenseBadge.setText("â³ ØªØ¬Ø±ÙŠØ¨ÙŠ: Ù…ØªØ¨Ù‚ÙŠ " + days + " ÙŠÙˆÙ…");
            lblLicenseBadge.setStyle("-fx-background-color: #E0F2FE; -fx-text-fill: #0369A1; -fx-border-color: #0284C7; -fx-border-radius: 20; -fx-background-radius: 20; -fx-padding: 4 10; -fx-font-size: 11px; -fx-font-weight: bold; -fx-cursor: hand;");
        } else if (state.getMode() == LicenseState.Mode.FULL) {
            lblLicenseBadge.setText("âœ… Ù†Ø³Ø®Ø© Ù…Ø±Ø®ØµØ© PRO");
            lblLicenseBadge.setStyle("-fx-background-color: #D1FAE5; -fx-text-fill: #065F46; -fx-border-color: #10B981; -fx-border-radius: 20; -fx-background-radius: 20; -fx-padding: 4 10; -fx-font-size: 11px; -fx-font-weight: bold; -fx-cursor: hand;");
        } else if (state.getMode() == LicenseState.Mode.EXPIRED) {
            lblLicenseBadge.setText("â›” Ø§Ù†ØªÙ‡Øª Ø§Ù„ØµÙ„Ø§Ø­ÙŠØ© (Ù…Ø·Ù„ÙˆØ¨ Ø§Ù„ØªÙØ¹ÙŠÙ„)");
            lblLicenseBadge.setStyle("-fx-background-color: #FEE2E2; -fx-text-fill: #991B1B; -fx-border-color: #EF4444; -fx-border-radius: 20; -fx-background-radius: 20; -fx-padding: 4 10; -fx-font-size: 11px; -fx-font-weight: bold; -fx-cursor: hand;");
            showLicenseDialog(true);
        } else {
            lblLicenseBadge.setText("ðŸ”„ Ø¬Ø§Ø±ÙŠ Ø§Ù„ØªØ­Ù‚Ù‚ Ù…Ù† Ø§Ù„ØªØ±Ø®ÙŠØµ");
            lblLicenseBadge.setStyle("-fx-background-color: #F1F5F9; -fx-text-fill: #475569; -fx-border-radius: 20; -fx-background-radius: 20; -fx-padding: 4 10; -fx-font-size: 11px; -fx-font-weight: bold; -fx-cursor: hand;");
        }
    }

    private void showLicenseDialog(boolean forceExpired) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        Stage mainStage = getStage();
        if (mainStage != null) stage.initOwner(mainStage);
        stage.setTitle("Ø¥Ø¯Ø§Ø±Ø© ØªØ±Ø®ÙŠØµ Ø§Ù„Ø¨Ø±Ù†Ø§Ù…Ø¬ â€” ElectroMeublePro");

        VBox root = new VBox(16);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: white; -fx-font-family: 'Almarai', Tahoma, Arial;");
        root.setPrefWidth(480);
        root.setNodeOrientation(javafx.geometry.NodeOrientation.RIGHT_TO_LEFT);

        Label title = new Label("ðŸ›¡ï¸ ØªØ±Ø®ÙŠØµ Ø¨Ø±Ù†Ø§Ù…Ø¬ ElectroMeublePro");
        title.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");

        LicenseState state = LicenseState.get();
        Label statusLbl = new Label();
        if (state.getMode() == LicenseState.Mode.FULL) {
            statusLbl.setText("Ø§Ù„Ø­Ø§Ù„Ø©: Ø§Ù„Ù†Ø³Ø®Ø© Ù…ÙØ¹Ù„Ø© Ø¨Ø´ÙƒÙ„ ÙƒØ§Ù…Ù„ ÙˆØ¯Ø§Ø¦Ù… (PRO)");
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

        VBox infoBox = new VBox(8);
        infoBox.setStyle("-fx-background-color: #F8FAFC; -fx-padding: 12; -fx-border-color: #E2E8F0; -fx-border-radius: 8; -fx-background-radius: 8;");
        Label lblInst = new Label("Ù…Ø¹Ø±Ù‘Ù Ø§Ù„Ø¬Ù‡Ø§Ø² (Installation ID): " + instId);
        lblInst.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
        infoBox.getChildren().add(lblInst);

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
            java.util.concurrent.CompletableFuture.runAsync(() -> {
                LicensingClient.ActivateResult res = LicensingClient.activate(key, instId, devId);
                Platform.runLater(() -> {
                    btnActivate.setDisable(false);
                    btnActivate.setText("ðŸ”‘ ØªÙØ¹ÙŠÙ„ Ø§Ù„ØªØ±Ø®ÙŠØµ Ø§Ù„Ø¢Ù†");
                    if (res.success) {
                        state.setMode(LicenseState.Mode.FULL);
                        state.setStatus("ACTIVE");
                        applyLicenseState(state);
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

        Button btnWhatsApp = new Button("ðŸ’¬ Ø·Ù„Ø¨ Ø§Ù„ØªÙØ¹ÙŠÙ„ Ø¹Ø¨Ø± ÙˆØ§ØªØ³Ø§Ø¨");
        btnWhatsApp.setStyle("-fx-background-color: #25D366; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 13px; -fx-padding: 8 16; -fx-background-radius: 8; -fx-cursor: hand;");
        btnWhatsApp.setMaxWidth(Double.MAX_VALUE);
        btnWhatsApp.setOnAction(e -> {
            try {
                String text = "Ø·Ù„Ø¨ ØªÙØ¹ÙŠÙ„ ElectroMeublePro\nØ§Ù„Ù…Ø¹Ø±Ù: " + instId;
                String url = "https://wa.me/213542562194?text=" + java.net.URLEncoder.encode(text, java.nio.charset.StandardCharsets.UTF_8);
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                    Desktop.getDesktop().browse(new URI(url));
                }
            } catch (Exception ex) {
                log.warn("Could not open WhatsApp link: {}", ex.getMessage());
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
