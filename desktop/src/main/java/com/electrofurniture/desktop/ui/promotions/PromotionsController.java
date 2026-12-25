package com.electrofurniture.desktop.ui.promotions;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.electrofurniture.desktop.core.i18n.I18n;
import com.electrofurniture.desktop.core.i18n.RtlUtil;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import com.electrofurniture.desktop.model.ProductItem;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class PromotionsController {

    private static final Logger log = LoggerFactory.getLogger(PromotionsController.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    @FXML private Button btnAddPromo;
    @FXML private Button btnRefresh;
    @FXML private ComboBox<String> cbPromoFilter;
    @FXML private TextField txtSearch;

    @FXML private Label lblActivePromos;
    @FXML private Label lblAvgDiscount;
    @FXML private Label lblReviewNeeded;
    @FXML private Label lblTotalProducts;

    @FXML private TableView<ProductItem> tablePromotions;
    @FXML private TableColumn<ProductItem, String> colSku;
    @FXML private TableColumn<ProductItem, String> colBarcode;
    @FXML private TableColumn<ProductItem, String> colName;
    @FXML private TableColumn<ProductItem, String> colRetailPrice;
    @FXML private TableColumn<ProductItem, String> colPromoPrice;
    @FXML private TableColumn<ProductItem, String> colSavings;
    @FXML private TableColumn<ProductItem, String> colPeriod;
    @FXML private TableColumn<ProductItem, String> colStatus;
    @FXML private TableColumn<ProductItem, String> colActions;

    private final ObservableList<ProductItem> masterProducts = FXCollections.observableArrayList();
    private FilteredList<ProductItem> filteredProducts;

    @FXML
    public void initialize() {
        cbPromoFilter.getItems().setAll(
                "جميع المنتجات",
                "العروض النشطة فقط 🔥",
                "عروض تحتاج مراجعة ⚠️",
                "عروض منتهية أو معطلة ⏸️",
                "منتجات بدون عروض"
        );
        cbPromoFilter.setValue("العروض النشطة فقط 🔥");

        setupTableColumns();

        filteredProducts = new FilteredList<>(masterProducts, p -> true);
        tablePromotions.setItems(filteredProducts);

        txtSearch.textProperty().addListener((obs, o, n) -> applyFilters());

        loadData();
    }

    private void setupTableColumns() {
        colSku.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSku()));
        colBarcode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBarcode()));
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDisplayName()));

        colRetailPrice.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getRetailPrice().setScale(2, RoundingMode.HALF_UP) + " دج"));

        colPromoPrice.setCellValueFactory(c -> {
            BigDecimal disc = c.getValue().getDiscountPrice();
            if (disc != null && disc.compareTo(BigDecimal.ZERO) > 0) {
                return new SimpleStringProperty(disc.setScale(2, RoundingMode.HALF_UP) + " دج");
            }
            return new SimpleStringProperty("—");
        });

        colSavings.setCellValueFactory(c -> {
            ProductItem p = c.getValue();
            BigDecimal disc = p.getDiscountPrice();
            BigDecimal retail = p.getRetailPrice();
            if (disc != null && disc.compareTo(BigDecimal.ZERO) > 0 && retail != null && retail.compareTo(BigDecimal.ZERO) > 0) {
                if (disc.compareTo(retail) < 0) {
                    BigDecimal diff = retail.subtract(disc);
                    BigDecimal pct = diff.multiply(BigDecimal.valueOf(100)).divide(retail, 1, RoundingMode.HALF_UP);
                    return new SimpleStringProperty("-" + pct + "% (توفير " + diff.setScale(0, RoundingMode.HALF_UP) + " دج)");
                }
            }
            return new SimpleStringProperty("—");
        });

        colSavings.setCellFactory(col -> new TableCell<>() {
            private final Label badge = new Label();
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || "—".equals(item)) {
                    setText(empty || item == null ? null : "—");
                    setGraphic(null);
                } else {
                    badge.setText(item);
                    badge.setStyle("-fx-background-color: #FEE2E2; -fx-text-fill: #991B1B; -fx-padding: 4 10; -fx-background-radius: 6; -fx-font-weight: bold; -fx-font-size: 11.5px;");
                    setGraphic(badge);
                    setText(null);
                }
            }
        });

        colPeriod.setCellValueFactory(c -> {
            ProductItem p = c.getValue();
            if (p.getDiscountPrice() == null) return new SimpleStringProperty("—");
            Instant start = p.getPromoStart();
            Instant end = p.getPromoEnd();
            if (start == null && end == null) return new SimpleStringProperty("دائم (بدون تاريخ انتهاء)");

            String s = start != null ? DATE_FMT.format(start.atZone(ZoneId.systemDefault()).toLocalDate()) : "الآن";
            String e = end != null ? DATE_FMT.format(end.atZone(ZoneId.systemDefault()).toLocalDate()) : "مفتوح";
            return new SimpleStringProperty(s + " ◄ " + e);
        });

        colStatus.setCellValueFactory(c -> {
            ProductItem p = c.getValue();
            if (p.getDiscountPrice() == null) return new SimpleStringProperty("بدون عرض");
            if (p.isPromoReviewNeeded()) return new SimpleStringProperty("بحاجة لمراجعة");
            if (!p.isPromoActive()) return new SimpleStringProperty("معطل مؤقتاً");
            Instant now = Instant.now();
            if (p.getPromoEnd() != null && now.isAfter(p.getPromoEnd())) return new SimpleStringProperty("منتهي الصلاحية");
            if (p.getPromoStart() != null && now.isBefore(p.getPromoStart())) return new SimpleStringProperty("مجدول قريباً");
            return new SimpleStringProperty("نشط ساري 🔥");
        });

        colStatus.setCellFactory(col -> new TableCell<>() {
            private final Label badge = new Label();
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                badge.setText(item);
                if (item.contains("نشط")) {
                    badge.setStyle("-fx-background-color: #DCFCE7; -fx-text-fill: #166534; -fx-padding: 4 10; -fx-background-radius: 6; -fx-font-weight: bold;");
                } else if (item.contains("مراجعة")) {
                    badge.setStyle("-fx-background-color: #E0F2FE; -fx-text-fill: #0284C7; -fx-padding: 4 10; -fx-background-radius: 6; -fx-font-weight: bold;");
                } else if (item.contains("منتهي") || item.contains("معطل")) {
                    badge.setStyle("-fx-background-color: #F1F5F9; -fx-text-fill: #64748B; -fx-padding: 4 10; -fx-background-radius: 6; -fx-font-weight: bold;");
                } else {
                    badge.setStyle("-fx-text-fill: #94A3B8;");
                }
                setGraphic(badge);
                setText(null);
            }
        });

        colActions.setCellValueFactory(c -> new SimpleStringProperty(""));
        colActions.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) { setGraphic(null); return; }

                ProductItem p = getTableView().getItems().get(getIndex());
                HBox box = new HBox(6);
                box.setAlignment(Pos.CENTER);

                Button btnEdit = new Button("✏️ تعديل");
                btnEdit.setStyle("-fx-background-color: #EFF6FF; -fx-text-fill: #1E6BFF; -fx-padding: 4 10; -fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 11px;");
                btnEdit.setOnAction(e -> openPromoEditor(p));

                Button btnToggle = new Button(p.isPromoActive() ? "⏹️ إيقاف" : "▶️ تفعيل");
                btnToggle.setStyle(p.isPromoActive()
                        ? "-fx-background-color: #FEF2F2; -fx-text-fill: #DC2626; -fx-padding: 4 10; -fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 11px;"
                        : "-fx-background-color: #ECFDF5; -fx-text-fill: #059669; -fx-padding: 4 10; -fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 11px;");
                btnToggle.setOnAction(e -> togglePromoActive(p));

                box.getChildren().addAll(btnEdit, btnToggle);
                setGraphic(box);
            }
        });
    }

    @FXML
    public void loadData() {
        ApiClient.getInstance().getAsync("/api/v1/products?size=300", JsonNode.class)
                .thenAccept(node -> {
                    if (node != null && node.has("content")) {
                        List<ProductItem> list = new ArrayList<>();
                        node.get("content").forEach(p -> {
                            try {
                                ProductItem item = ApiClient.getInstance().getObjectMapper().treeToValue(p, ProductItem.class);
                                list.add(item);
                            } catch (Exception ex) {
                                log.warn("Parse product error: {}", ex.getMessage());
                            }
                        });
                        Platform.runLater(() -> {
                            masterProducts.setAll(list);
                            applyFilters();
                            updateKpis();
                        });
                    }
                })
                .exceptionally(ex -> {
                    log.error("Load promotions failed: {}", ex.getMessage());
                    return null;
                });
    }

    @FXML
    public void applyFilters() {
        String filter = cbPromoFilter.getValue() != null ? cbPromoFilter.getValue() : "جميع المنتجات";
        String search = txtSearch.getText() != null ? txtSearch.getText().trim().toLowerCase() : "";

        filteredProducts.setPredicate(p -> {
            // Text search
            if (!search.isEmpty()) {
                boolean match = (p.getNameAr() != null && p.getNameAr().toLowerCase().contains(search))
                        || (p.getNameFr() != null && p.getNameFr().toLowerCase().contains(search))
                        || (p.getSku() != null && p.getSku().toLowerCase().contains(search))
                        || (p.getBarcode() != null && p.getBarcode().toLowerCase().contains(search));
                if (!match) return false;
            }

            // Category filter
            if (filter.contains("النشطة")) {
                return p.isPromotionValid();
            } else if (filter.contains("مراجعة")) {
                return p.isPromoReviewNeeded();
            } else if (filter.contains("منتهية أو معطلة")) {
                return p.getDiscountPrice() != null && !p.isPromotionValid();
            } else if (filter.contains("بدون عروض")) {
                return p.getDiscountPrice() == null;
            }
            return true;
        });
    }

    private void updateKpis() {
        int total = masterProducts.size();
        int active = 0;
        int review = 0;
        double sumPct = 0;
        int pctCount = 0;

        for (ProductItem p : masterProducts) {
            if (p.isPromotionValid()) {
                active++;
                BigDecimal disc = p.getDiscountPrice();
                BigDecimal retail = p.getRetailPrice();
                if (disc != null && retail != null && retail.compareTo(BigDecimal.ZERO) > 0 && disc.compareTo(retail) < 0) {
                    double pct = retail.subtract(disc).doubleValue() / retail.doubleValue() * 100.0;
                    sumPct += pct;
                    pctCount++;
                }
            }
            if (p.isPromoReviewNeeded()) {
                review++;
            }
        }

        lblTotalProducts.setText(String.valueOf(total));
        lblActivePromos.setText(String.valueOf(active));
        lblReviewNeeded.setText(String.valueOf(review));
        if (pctCount > 0) {
            lblAvgDiscount.setText(String.format(Locale.US, "%.1f%%", sumPct / pctCount));
        } else {
            lblAvgDiscount.setText("0%");
        }
    }

    @FXML
    private void handleOpenCreatePromo() {
        if (masterProducts.isEmpty()) {
            Alert a = new Alert(Alert.AlertType.WARNING, "لا توجد منتجات مسجلة لإضافة عرض ترويجي لها.", ButtonType.OK);
            ThemeManager.styleDialog(a);
            a.showAndWait();
            return;
        }
        openPromoEditor(null);
    }

    private void togglePromoActive(ProductItem p) {
        boolean newState = !p.isPromoActive();
        Map<String, Object> req = new HashMap<>();
        req.put("discountPrice", p.getDiscountPrice());
        req.put("promoStart", p.getPromoStart());
        req.put("promoEnd", p.getPromoEnd());
        req.put("promoActive", newState);
        req.put("promoReviewNeeded", false);

        ApiClient.getInstance().putAsync("/api/v1/products/" + p.getId() + "/promotion", req, JsonNode.class)
                .thenAccept(v -> Platform.runLater(this::loadData))
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        Alert a = new Alert(Alert.AlertType.ERROR, "فشل تغيير حالة العرض: " + ex.getMessage(), ButtonType.OK);
                        ThemeManager.styleDialog(a);
                        a.showAndWait();
                    });
                    return null;
                });
    }

    private void openPromoEditor(ProductItem preselected) {
        Stage dlg = new Stage();
        dlg.initModality(Modality.APPLICATION_MODAL);
        dlg.setTitle(preselected != null ? "تعديل العرض الترويجي — " + preselected.getDisplayName() : "إنشاء عرض ترويجي جديد");

        VBox root = new VBox(16);
        root.setPadding(new Insets(22));
        root.setStyle("-fx-background-color: white;");

        // Product Selector / Display
        ComboBox<ProductItem> cbProd = new ComboBox<>(masterProducts);
        cbProd.setMaxWidth(Double.MAX_VALUE);
        cbProd.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(ProductItem item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getDisplayName() + " [" + item.getSku() + "] — " + item.getRetailPrice() + " دج");
            }
        });
        cbProd.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(ProductItem item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getDisplayName() + " [" + item.getSku() + "] — " + item.getRetailPrice() + " دج");
            }
        });

        if (preselected != null) {
            cbProd.setValue(preselected);
            cbProd.setDisable(true);
        } else if (!masterProducts.isEmpty()) {
            cbProd.setValue(masterProducts.get(0));
        }

        // Pricing Info Grid
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(12);
        grid.setAlignment(Pos.CENTER_RIGHT);

        TextField txtRetail = new TextField();
        txtRetail.setEditable(false);
        txtRetail.setStyle("-fx-background-color: #F1F5F9; -fx-font-weight: bold;");

        TextField txtCost = new TextField();
        txtCost.setEditable(false);
        txtCost.setStyle("-fx-background-color: #F1F5F9; -fx-text-fill: #64748B;");

        TextField txtPromoPrice = new TextField();
        txtPromoPrice.setPromptText("مثال: 45000");

        TextField txtDiscountPct = new TextField();
        txtDiscountPct.setPromptText("مثال: 15");

        Label lblSavingsResult = new Label();
        lblSavingsResult.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #E11D48;");

        // Date range
        DatePicker dpStart = new DatePicker();
        dpStart.setPromptText("تاريخ البداية (اختياري)");
        dpStart.setMaxWidth(Double.MAX_VALUE);

        DatePicker dpEnd = new DatePicker();
        dpEnd.setPromptText("تاريخ النهاية (اختياري)");
        dpEnd.setMaxWidth(Double.MAX_VALUE);

        CheckBox chkActive = new CheckBox("تفعيل العرض الترويجي فوراً");
        chkActive.setSelected(true);
        chkActive.setStyle("-fx-font-weight: bold;");

        Runnable updateFieldsFromProduct = () -> {
            ProductItem sel = cbProd.getValue();
            if (sel != null) {
                txtRetail.setText(sel.getRetailPrice() + " دج");
                txtCost.setText(sel.getPurchasePrice() + " دج");
                if (sel.getDiscountPrice() != null && sel.getDiscountPrice().compareTo(BigDecimal.ZERO) > 0) {
                    txtPromoPrice.setText(sel.getDiscountPrice().toString());
                    if (sel.getRetailPrice().compareTo(BigDecimal.ZERO) > 0) {
                        BigDecimal diff = sel.getRetailPrice().subtract(sel.getDiscountPrice());
                        BigDecimal pct = diff.multiply(BigDecimal.valueOf(100)).divide(sel.getRetailPrice(), 1, RoundingMode.HALF_UP);
                        txtDiscountPct.setText(pct.toString());
                        lblSavingsResult.setText("مقدار التوفير: " + diff.setScale(2, RoundingMode.HALF_UP) + " دج (" + pct + "%)");
                    }
                } else {
                    txtPromoPrice.clear();
                    txtDiscountPct.clear();
                    lblSavingsResult.setText("");
                }
                if (sel.getPromoStart() != null) {
                    dpStart.setValue(sel.getPromoStart().atZone(ZoneId.systemDefault()).toLocalDate());
                } else {
                    dpStart.setValue(null);
                }
                if (sel.getPromoEnd() != null) {
                    dpEnd.setValue(sel.getPromoEnd().atZone(ZoneId.systemDefault()).toLocalDate());
                } else {
                    dpEnd.setValue(null);
                }
                chkActive.setSelected(sel.isPromoActive() || sel.getDiscountPrice() == null);
            }
        };

        cbProd.setOnAction(e -> updateFieldsFromProduct.run());
        updateFieldsFromProduct.run();

        // Bi-directional price / pct calculation
        txtPromoPrice.textProperty().addListener((obs, o, n) -> {
            if (!txtPromoPrice.isFocused()) return;
            try {
                String val = n.trim().replaceAll("[^0-9.]", "");
                ProductItem sel = cbProd.getValue();
                if (!val.isBlank() && sel != null && sel.getRetailPrice().compareTo(BigDecimal.ZERO) > 0) {
                    BigDecimal promo = new BigDecimal(val);
                    BigDecimal retail = sel.getRetailPrice();
                    if (promo.compareTo(retail) < 0 && promo.compareTo(BigDecimal.ZERO) > 0) {
                        BigDecimal diff = retail.subtract(promo);
                        BigDecimal pct = diff.multiply(BigDecimal.valueOf(100)).divide(retail, 1, RoundingMode.HALF_UP);
                        txtDiscountPct.setText(pct.toString());
                        lblSavingsResult.setText("مقدار التوفير: " + diff.setScale(2, RoundingMode.HALF_UP) + " دج (" + pct + "%)");
                    } else if (promo.compareTo(retail) >= 0) {
                        lblSavingsResult.setText("⚠️ سعر العرض يجب أن يكون أقل من سعر البيع (" + retail + " دج)");
                    }
                }
            } catch (Exception ignored) {}
        });

        txtDiscountPct.textProperty().addListener((obs, o, n) -> {
            if (!txtDiscountPct.isFocused()) return;
            try {
                String val = n.trim().replaceAll("[^0-9.]", "");
                ProductItem sel = cbProd.getValue();
                if (!val.isBlank() && sel != null && sel.getRetailPrice().compareTo(BigDecimal.ZERO) > 0) {
                    double pct = Double.parseDouble(val);
                    if (pct > 0 && pct < 100) {
                        BigDecimal retail = sel.getRetailPrice();
                        BigDecimal discount = retail.multiply(BigDecimal.valueOf(pct / 100.0));
                        BigDecimal promo = retail.subtract(discount).setScale(0, RoundingMode.HALF_UP);
                        txtPromoPrice.setText(promo.toString());
                        lblSavingsResult.setText("مقدار التوفير: " + discount.setScale(2, RoundingMode.HALF_UP) + " دج (" + pct + "%)");
                    }
                }
            } catch (Exception ignored) {}
        });

        int row = 0;
        grid.add(new Label("المنتج المراد تخفيضه:"), 1, row);
        grid.add(cbProd, 0, row++);

        grid.add(new Label("سعر البيع الحالي بالتجزئة:"), 1, row);
        grid.add(txtRetail, 0, row++);

        grid.add(new Label("سعر التكلفة / الشراء:"), 1, row);
        grid.add(txtCost, 0, row++);

        grid.add(new Label("سعر العرض الترويجي (دج) *:"), 1, row);
        grid.add(txtPromoPrice, 0, row++);

        grid.add(new Label("أو نسبة الخصم (%):"), 1, row);
        grid.add(txtDiscountPct, 0, row++);

        grid.add(new Label("تحليل التوفير:"), 1, row);
        grid.add(lblSavingsResult, 0, row++);

        grid.add(new Label("تاريخ بداية العرض:"), 1, row);
        grid.add(dpStart, 0, row++);

        grid.add(new Label("تاريخ نهاية العرض:"), 1, row);
        grid.add(dpEnd, 0, row++);

        grid.add(new Label("حالة التفعيل:"), 1, row);
        grid.add(chkActive, 0, row++);

        Button btnSave = new Button("✓ حفظ وتطبيق العرض");
        btnSave.setStyle("-fx-background-color: #E11D48; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 24; -fx-background-radius: 8; -fx-cursor: hand;");

        Button btnRemove = new Button("🗑️ إزالة العرض بالكامل");
        btnRemove.setStyle("-fx-background-color: #F1F5F9; -fx-text-fill: #DC2626; -fx-padding: 10 18; -fx-background-radius: 8; -fx-cursor: hand;");
        btnRemove.setOnAction(e -> {
            ProductItem sel = cbProd.getValue();
            if (sel != null) {
                Map<String, Object> req = new HashMap<>();
                req.put("discountPrice", null);
                req.put("promoStart", null);
                req.put("promoEnd", null);
                req.put("promoActive", false);
                req.put("promoReviewNeeded", false);
                ApiClient.getInstance().putAsync("/api/v1/products/" + sel.getId() + "/promotion", req, JsonNode.class)
                        .thenAccept(v -> Platform.runLater(() -> {
                            loadData();
                            dlg.close();
                        }));
            }
        });

        btnSave.setOnAction(e -> {
            ProductItem sel = cbProd.getValue();
            if (sel == null) return;

            String promoStr = txtPromoPrice.getText().trim().replaceAll("[^0-9.]", "");
            if (promoStr.isBlank()) {
                Alert a = new Alert(Alert.AlertType.WARNING, "يرجى تحديد سعر العرض الترويجي أو نسبة الخصم.", ButtonType.OK);
                ThemeManager.styleDialog(a);
                a.showAndWait();
                return;
            }

            BigDecimal promo = new BigDecimal(promoStr);
            if (promo.compareTo(sel.getRetailPrice()) >= 0) {
                Alert a = new Alert(Alert.AlertType.WARNING, "سعر العرض الترويجي (" + promo + " دج) يجب أن يكون أقل من سعر البيع الحالي (" + sel.getRetailPrice() + " دج).", ButtonType.OK);
                ThemeManager.styleDialog(a);
                a.showAndWait();
                return;
            }

            btnSave.setDisable(true);

            Map<String, Object> req = new HashMap<>();
            req.put("discountPrice", promo);
            req.put("promoActive", chkActive.isSelected());
            req.put("promoReviewNeeded", false);

            if (dpStart.getValue() != null) {
                req.put("promoStart", dpStart.getValue().atStartOfDay(ZoneId.systemDefault()).toInstant());
            } else {
                req.put("promoStart", null);
            }

            if (dpEnd.getValue() != null) {
                req.put("promoEnd", dpEnd.getValue().atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant());
            } else {
                req.put("promoEnd", null);
            }

            ApiClient.getInstance().putAsync("/api/v1/products/" + sel.getId() + "/promotion", req, JsonNode.class)
                    .thenAccept(v -> Platform.runLater(() -> {
                        loadData();
                        dlg.close();
                    }))
                    .exceptionally(ex -> {
                        Platform.runLater(() -> {
                            btnSave.setDisable(false);
                            Alert a = new Alert(Alert.AlertType.ERROR, "فشل حفظ العرض: " + ex.getMessage(), ButtonType.OK);
                            ThemeManager.styleDialog(a);
                            a.showAndWait();
                        });
                        return null;
                    });
        });

        HBox btnBox = new HBox(12, btnRemove, btnSave);
        btnBox.setAlignment(Pos.CENTER_LEFT);

        root.getChildren().addAll(new Label("بيانات العرض الترويجي والتخفيض"), grid, btnBox);

        Scene s = new Scene(root, 520, 520);
        RtlUtil.applyRtl(root);
        ThemeManager.registerScene(s);
        ThemeManager.applyTheme(s);
        I18n.applyOrientation(s);
        dlg.setScene(s);
        dlg.showAndWait();
    }
}
