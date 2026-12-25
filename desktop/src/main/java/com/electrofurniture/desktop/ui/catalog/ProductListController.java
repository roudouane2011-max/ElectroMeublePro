package com.electrofurniture.desktop.ui.catalog;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.electrofurniture.desktop.core.i18n.I18n;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import com.electrofurniture.desktop.model.ProductItem;
import com.electrofurniture.desktop.model.InventoryProduct;
import com.electrofurniture.desktop.ui.products.wizard.ProductWizardDialog;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

public class ProductListController {

    private static final Logger log = LoggerFactory.getLogger(ProductListController.class);

    @FXML private TextField txtSearch;
    @FXML private TableView<ProductItem> tableProducts;
    @FXML private TableColumn<ProductItem, String> colSku;
    @FXML private TableColumn<ProductItem, String> colBarcode;
    @FXML private TableColumn<ProductItem, String> colName;
    @FXML private TableColumn<ProductItem, String> colType;
    @FXML private TableColumn<ProductItem, String> colCost;
    @FXML private TableColumn<ProductItem, String> colRetail;
    @FXML private TableColumn<ProductItem, String> colDiscount;
    @FXML private Button btnToggleOffers;
    @FXML private TableColumn<ProductItem, String> colWarranty;
    @FXML private TableColumn<ProductItem, String> colHasSerial;

    private final ObservableList<ProductItem> productList = FXCollections.observableArrayList();
    private FilteredList<ProductItem> filteredList;
    private boolean onlyOffersFilter = false;

    @FXML
    public void initialize() {
        colSku.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSku()));
        colBarcode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBarcode()));
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDisplayName()));
        colType.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getProductType()));

        colCost.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getPurchasePrice().setScale(2, RoundingMode.HALF_UP) + " " + I18n.get("common.currency")));

        colRetail.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getRetailPrice().setScale(2, RoundingMode.HALF_UP) + " " + I18n.get("common.currency")));

        colDiscount.setCellValueFactory(c -> {
            ProductItem p = c.getValue();
            if (p != null && p.isPromotionValid()) {
                BigDecimal disc = p.getDiscountPrice();
                BigDecimal retail = p.getRetailPrice();
                String percent = "";
                if (retail != null && retail.compareTo(BigDecimal.ZERO) > 0 && disc.compareTo(retail) < 0) {
                    BigDecimal diff = retail.subtract(disc);
                    BigDecimal pct = diff.multiply(BigDecimal.valueOf(100)).divide(retail, 0, RoundingMode.HALF_UP);
                    percent = " (" + I18n.get("product.promo.percent", pct.toString()) + ")";
                }
                String formattedPrice = disc.setScale(2, RoundingMode.HALF_UP) + " " + I18n.get("common.currency");
                return new SimpleStringProperty(formattedPrice + percent);
            }
            return new SimpleStringProperty("—");
        });

        colDiscount.setCellFactory(col -> new TableCell<>() {
            private final Label badge = new Label();
            {
                badge.getStyleClass().addAll("badge", "badge-warning");
            }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || "—".equals(item)) {
                    setText(empty || item == null ? null : "—");
                    setGraphic(null);
                } else {
                    badge.setText(item);
                    setGraphic(badge);
                    setText(null);
                }
            }
        });

        colWarranty.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getWarrantyMonths() > 0 ? c.getValue().getWarrantyMonths() + " شهر" : "-"));

        colHasSerial.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().isHasSerialNumber() ? I18n.get("common.yes") : I18n.get("common.no")));

        colHasSerial.setCellFactory(col -> new TableCell<>() {
            private final Label badge = new Label();
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    badge.setText(item);
                    badge.getStyleClass().clear();
                    badge.getStyleClass().add("badge");
                    if (I18n.get("common.yes").equals(item)) {
                        badge.getStyleClass().add("badge-success");
                    }
                    setGraphic(badge);
                    setText(null);
                }
            }
        });

        filteredList = new FilteredList<>(productList, p -> true);
        tableProducts.setItems(filteredList);

        txtSearch.textProperty().addListener((obs, oldVal, newVal) -> applyProductFilter());

        loadProducts();
    }

    private void applyProductFilter() {
        String query = txtSearch != null ? txtSearch.getText() : "";
        filteredList.setPredicate(p -> {
            if (onlyOffersFilter) {
                if (p == null || !p.isPromotionValid()) {
                    return false;
                }
            }
            if (query == null || query.isBlank()) return true;
            String lower = query.toLowerCase().trim();
            return (p.getSku() != null && p.getSku().toLowerCase().contains(lower))
                    || (p.getBarcode() != null && p.getBarcode().toLowerCase().contains(lower))
                    || (p.getNameAr() != null && p.getNameAr().toLowerCase().contains(lower))
                    || (p.getNameFr() != null && p.getNameFr().toLowerCase().contains(lower));
        });
    }

    @FXML
    public void handleToggleOffersFilter() {
        onlyOffersFilter = !onlyOffersFilter;
        if (btnToggleOffers != null) {
            if (onlyOffersFilter) {
                btnToggleOffers.setStyle("-fx-background-color: #E11D48; -fx-text-fill: white; -fx-font-weight: bold;");
                btnToggleOffers.setText(I18n.get("catalog.filter.all_products"));
            } else {
                btnToggleOffers.setStyle("");
                btnToggleOffers.setText(I18n.get("catalog.filter.promotions_only"));
            }
        }
        applyProductFilter();
    }

    @FXML
    public void loadProducts() {
        ApiClient.getInstance().getAsync("/api/v1/products?size=300", JsonNode.class)
                .thenAccept(node -> {
                    if (node != null && node.has("content")) {
                        List<ProductItem> items = new ArrayList<>();
                        node.get("content").forEach(p -> {
                            try {
                                ProductItem item = ApiClient.getInstance().getObjectMapper().treeToValue(p, ProductItem.class);
                                items.add(item);
                            } catch (Exception e) {
                                log.warn("Error parsing product: {}", e.getMessage());
                            }
                        });
                        Platform.runLater(() -> productList.setAll(items));
                    }
                }).exceptionally(ex -> null);
    }

    @FXML
    private void handleAddNewProduct() {
        try {
            Stage owner = txtSearch != null && txtSearch.getScene() != null
                    ? (Stage) txtSearch.getScene().getWindow()
                    : null;

            ProductWizardDialog wizard = new ProductWizardDialog(owner, (InventoryProduct p) -> {
                // بعد إنشاء المنتج، حدّث جدول المنتجات
                Platform.runLater(this::loadProducts);
            });
            wizard.show();
        } catch (Exception e) {
            log.error("Failed to open ProductWizardDialog: {}", e.getMessage(), e);
            Alert a = new Alert(Alert.AlertType.ERROR,
                    "فشل فتح معالج إضافة المنتج: " + e.getMessage(),
                    ButtonType.OK);
            ThemeManager.styleDialog(a);
            a.showAndWait();
        }
    }
}
