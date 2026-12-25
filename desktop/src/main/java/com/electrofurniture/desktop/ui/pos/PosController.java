package com.electrofurniture.desktop.ui.pos;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.electrofurniture.desktop.core.i18n.I18n;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import com.electrofurniture.desktop.model.CartItem;
import com.electrofurniture.desktop.model.CustomerItem;
import com.electrofurniture.desktop.model.ProductItem;
import com.electrofurniture.desktop.model.WarehouseItem;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

public class PosController {

    private static final Logger log = LoggerFactory.getLogger(PosController.class);

    @FXML private TextField txtSearch;
    @FXML private ComboBox<WarehouseItem> cbWarehouse;
    @FXML private ComboBox<CustomerItem> cbCustomer;

    @FXML private TableView<CartItem> tableCart;
    @FXML private TableColumn<CartItem, String> colCartItem;
    @FXML private TableColumn<CartItem, Void> colCartQty;
    @FXML private TableColumn<CartItem, String> colCartPrice;
    @FXML private TableColumn<CartItem, String> colCartSubtotal;
    @FXML private TableColumn<CartItem, Void> colCartRemove;

    @FXML private Label lblSubtotal;
    @FXML private TextField txtDiscount;
    @FXML private TextField txtDeliveryFee;
    @FXML private Label lblGrandTotal;
    @FXML private Button btnCheckout;

    private final ObservableList<ProductItem> productList = FXCollections.observableArrayList();
    private final ObservableList<CartItem> cartItems = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        setupCartTable();

        txtDiscount.textProperty().addListener((obs, o, n) -> updateTotals());
        txtDeliveryFee.textProperty().addListener((obs, o, n) -> updateTotals());

        loadWarehouses();
        loadCustomers();
        loadProducts();
    }

    private void setupCartTable() {
        tableCart.setItems(cartItems);

        colCartItem.setCellValueFactory(c -> {
            String desc = c.getValue().getProductName();
            if (c.getValue().getSerialNumber() != null && !c.getValue().getSerialNumber().isBlank()) {
                desc += " [S/N: " + c.getValue().getSerialNumber() + "]";
            }
            return new SimpleStringProperty(desc);
        });

        colCartPrice.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getUnitPrice().setScale(2, RoundingMode.HALF_UP) + " " + I18n.get("common.currency")));

        colCartSubtotal.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getSubtotal().setScale(2, RoundingMode.HALF_UP) + " " + I18n.get("common.currency")));

        // Quantity cell with - / + buttons
        colCartQty.setCellFactory(col -> new TableCell<>() {
            private final Button btnMinus = new Button("-");
            private final Label lblQty = new Label();
            private final Button btnPlus = new Button("+");
            private final HBox box = new HBox(4, btnMinus, lblQty, btnPlus);
            {
                box.setAlignment(Pos.CENTER);
                btnMinus.setStyle("-fx-padding: 2 8;");
                btnPlus.setStyle("-fx-padding: 2 8;");
                btnMinus.setOnAction(e -> {
                    CartItem item = getTableView().getItems().get(getIndex());
                    if (item.getQuantity() > 1) {
                        item.setQuantity(item.getQuantity() - 1);
                        tableCart.refresh();
                        updateTotals();
                    } else {
                        cartItems.remove(item);
                        updateTotals();
                    }
                });
                btnPlus.setOnAction(e -> {
                    CartItem item = getTableView().getItems().get(getIndex());
                    item.setQuantity(item.getQuantity() + 1);
                    tableCart.refresh();
                    updateTotals();
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    CartItem ci = getTableView().getItems().get(getIndex());
                    lblQty.setText(String.valueOf(ci.getQuantity()));
                    setGraphic(box);
                }
            }
        });

        // Remove cell
        colCartRemove.setCellFactory(col -> new TableCell<>() {
            private final Button btnRemove = new Button("X");
            {
                btnRemove.setStyle("-fx-background-color: transparent; -fx-cursor: hand; -fx-text-fill: -color-danger;");
                btnRemove.setOnAction(e -> {
                    CartItem item = getTableView().getItems().get(getIndex());
                    cartItems.remove(item);
                    updateTotals();
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btnRemove);
            }
        });
    }

    @FXML
    private void handleBarcodeScan() {
        String query = txtSearch.getText().trim();
        if (query.isEmpty()) return;

        // Exact match on barcode or SKU
        for (ProductItem p : productList) {
            if (query.equalsIgnoreCase(p.getBarcode()) || query.equalsIgnoreCase(p.getSku())) {
                addToCart(p);
                txtSearch.clear();
                return;
            }
        }

        // Fallback: partial name match
        for (ProductItem p : productList) {
            String name = p.getDisplayName();
            if (name != null && name.toLowerCase().contains(query.toLowerCase())) {
                addToCart(p);
                txtSearch.clear();
                return;
            }
        }

        showAlert(Alert.AlertType.WARNING, I18n.isRtl() ? ("لم يتم العثور على المنتج: " + query) : ("Produit non trouvé: " + query));
        txtSearch.clear();
    }

    public void addToCart(ProductItem product) {
        if (product == null) return;

        String serialNumber = "";
        if (product.isHasSerialNumber()) {
            TextInputDialog dialog = new TextInputDialog();
            dialog.setTitle(I18n.get("pos.serialPrompt"));
            dialog.setHeaderText(product.getDisplayName());
            dialog.setContentText(I18n.get("pos.serial.content"));
            ThemeManager.styleDialog(dialog);

            Optional<String> res = dialog.showAndWait();
            if (res.isPresent() && !res.get().isBlank()) {
                serialNumber = res.get().trim();
            }
        }

        // Increment quantity if not serial-tracked and already in cart
        if (!product.isHasSerialNumber()) {
            for (CartItem ci : cartItems) {
                if (ci.getProductId().equals(product.getId())) {
                    ci.setQuantity(ci.getQuantity() + 1);
                    tableCart.refresh();
                    updateTotals();
                    return;
                }
            }
        }

        CartItem newItem = new CartItem(product);
        newItem.setSerialNumber(serialNumber);
        cartItems.add(newItem);
        updateTotals();
    }

    private void updateTotals() {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem item : cartItems) {
            subtotal = subtotal.add(item.getSubtotal());
        }

        BigDecimal discount = parseBigDecimal(txtDiscount.getText());
        BigDecimal delivery = parseBigDecimal(txtDeliveryFee.getText());

        BigDecimal grandTotal = subtotal.subtract(discount).add(delivery);
        if (grandTotal.compareTo(BigDecimal.ZERO) < 0) grandTotal = BigDecimal.ZERO;

        String curr = I18n.get("common.currency");
        lblSubtotal.setText(subtotal.setScale(2, RoundingMode.HALF_UP) + " " + curr);
        lblGrandTotal.setText(grandTotal.setScale(2, RoundingMode.HALF_UP) + " " + curr);
    }

    private BigDecimal parseBigDecimal(String str) {
        if (str == null || str.isBlank()) return BigDecimal.ZERO;
        try {
            return new BigDecimal(str.trim());
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    @FXML
    private void handleDiscount5() {
        applyPercentageDiscount(new BigDecimal("0.05"));
    }

    @FXML
    private void handleDiscount10() {
        applyPercentageDiscount(new BigDecimal("0.10"));
    }

    @FXML
    private void handleDiscount15() {
        applyPercentageDiscount(new BigDecimal("0.15"));
    }

    @FXML
    private void handleDiscountZero() {
        txtDiscount.setText("0.00");
        updateTotals();
    }

    private void applyPercentageDiscount(BigDecimal rate) {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem item : cartItems) {
            subtotal = subtotal.add(item.getSubtotal());
        }
        BigDecimal disc = subtotal.multiply(rate).setScale(2, RoundingMode.HALF_UP);
        txtDiscount.setText(disc.toPlainString());
        updateTotals();
    }

    @FXML
    private void handleClearCart() {
        cartItems.clear();
        updateTotals();
    }

    @FXML
    private void handleCheckout() {
        if (cartItems.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, I18n.get("pos.emptyCart"));
            return;
        }

        WarehouseItem warehouse = cbWarehouse.getValue();
        if (warehouse == null) {
            showAlert(Alert.AlertType.WARNING, I18n.isRtl() ? "يرجى تحديد المستودع قبل إتمام عملية البيع" : "Veuillez sélectionner un entrepôt avant d'encaisser");
            return;
        }

        CustomerItem customer = cbCustomer.getValue();

        try {
            ResourceBundle bundle = ResourceBundle.getBundle("i18n.messages", I18n.getLocale());
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/checkout_dialog.fxml"), bundle);
            Parent root = loader.load();

            CheckoutDialogController controller = loader.getController();

            BigDecimal subtotal = parseBigDecimal(lblSubtotal.getText().replace(I18n.get("common.currency"), ""));
            BigDecimal discount = parseBigDecimal(txtDiscount.getText());
            BigDecimal delivery = parseBigDecimal(txtDeliveryFee.getText());
            BigDecimal grandTotal = parseBigDecimal(lblGrandTotal.getText().replace(I18n.get("common.currency"), ""));

            controller.initData(warehouse, customer, cartItems, subtotal, discount, delivery, grandTotal, () -> {
                handleClearCart();
                loadProducts();
            });

            Stage stage = new Stage();
            stage.setTitle(I18n.get("checkout.title"));
            stage.initModality(Modality.APPLICATION_MODAL);
            Scene scene = new Scene(root);
            ThemeManager.registerScene(scene);
            I18n.applyOrientation(scene);

            stage.setScene(scene);
            stage.showAndWait();
        } catch (Exception e) {
            log.error("Failed to open checkout dialog: {}", e.getMessage(), e);
            showAlert(Alert.AlertType.ERROR, "Error opening checkout: " + e.getMessage());
        }
    }

    public void loadProducts() {
        ApiClient.getInstance().getAsync("/api/v1/products?size=200", JsonNode.class)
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

    private void loadWarehouses() {
        ApiClient.getInstance().getAsync("/api/v1/warehouses", new TypeReference<List<WarehouseItem>>() {})
                .thenAccept(list -> Platform.runLater(() -> {
                    cbWarehouse.getItems().setAll(list);
                    if (!list.isEmpty()) {
                        cbWarehouse.setValue(list.get(0));
                    }
                })).exceptionally(ex -> null);
    }

    private void loadCustomers() {
        ApiClient.getInstance().getAsync("/api/v1/customers?size=100", JsonNode.class)
                .thenAccept(node -> {
                    if (node != null && node.has("content")) {
                        List<CustomerItem> list = new ArrayList<>();
                        list.add(new CustomerItem(null, I18n.get("pos.walkInCustomer"), null));

                        node.get("content").forEach(c -> {
                            try {
                                CustomerItem item = ApiClient.getInstance().getObjectMapper().treeToValue(c, CustomerItem.class);
                                list.add(item);
                            } catch (Exception e) {
                                log.warn("Error parsing customer: {}", e.getMessage());
                            }
                        });

                        Platform.runLater(() -> {
                            cbCustomer.getItems().setAll(list);
                            cbCustomer.setValue(list.get(0));
                        });
                    }
                }).exceptionally(ex -> null);
    }

    private void showAlert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type, message, ButtonType.OK);
        ThemeManager.styleDialog(alert);
        alert.showAndWait();
    }
}