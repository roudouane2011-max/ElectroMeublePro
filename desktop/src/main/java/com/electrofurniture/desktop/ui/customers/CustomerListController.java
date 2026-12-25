package com.electrofurniture.desktop.ui.customers;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.electrofurniture.desktop.core.i18n.RtlUtil;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import com.electrofurniture.desktop.model.CustomerItem;
import com.electrofurniture.desktop.ui.customers.wizard.CustomerWizardDialog;
import javafx.stage.Stage;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

public class CustomerListController {

    private static final Logger log = LoggerFactory.getLogger(CustomerListController.class);

    @FXML private TextField txtSearch;
    @FXML private Button btnFilterAll;
    @FXML private Button btnFilterCash;
    @FXML private Button btnFilterCredit;
    @FXML private Button btnFilterInstallment;

    @FXML private TableView<CustomerItem> tableCustomers;
    @FXML private TableColumn<CustomerItem, String> colName;
    @FXML private TableColumn<CustomerItem, String> colPhone;
    @FXML private TableColumn<CustomerItem, String> colCity;
    @FXML private TableColumn<CustomerItem, String> colBalance;
    @FXML private TableColumn<CustomerItem, String> colCreditLimit;
    @FXML private TableColumn<CustomerItem, Label> colType;
    @FXML private TableColumn<CustomerItem, Label> colFilePct;
    @FXML private TableColumn<CustomerItem, HBox> colAction;

    private final ObservableList<CustomerItem> customerList = FXCollections.observableArrayList();
    private FilteredList<CustomerItem> filteredList;
    private String currentTypeFilter = null;

    @FXML
    public void initialize() {
        setupColumns();

        filteredList = new FilteredList<>(customerList, c -> true);
        tableCustomers.setItems(filteredList);

        txtSearch.textProperty().addListener((obs, o, n) -> applyFilters());

        loadCustomers();
    }

    private void setupColumns() {
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        colPhone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPhone1()));
        colCity.setCellValueFactory(c -> new SimpleStringProperty(
                (c.getValue().getCity() != null ? c.getValue().getCity() : "")
                        + (c.getValue().getWilaya() != null ? " (" + c.getValue().getWilaya() + ")" : "")));

        colBalance.setCellValueFactory(c -> {
            BigDecimal bal = c.getValue().getCreditBalance();
            if (bal == null) bal = BigDecimal.ZERO;
            return new SimpleStringProperty(bal.setScale(2, RoundingMode.HALF_UP) + " دج");
        });

        colCreditLimit.setCellValueFactory(c -> {
            BigDecimal lim = c.getValue().getCreditLimit();
            if (lim == null) lim = BigDecimal.ZERO;
            return new SimpleStringProperty(lim.setScale(2, RoundingMode.HALF_UP) + " دج");
        });

        // Customer type badge
        colType.setCellValueFactory(c -> {
            String type = c.getValue().getCustomerType();
            if (type == null) type = "CLIENT_COMPTANT";
            Label badge = new Label();
            badge.getStyleClass().add("badge-pill");
            switch (type) {
                case "CLIENT_FACILITES" -> {
                    badge.setText("تقسيط");
                    badge.setStyle("-fx-background-color: #EFF6FF; -fx-text-fill: #1E6BFF; -fx-font-weight: bold; -fx-padding: 3 10; -fx-background-radius: 6;");
                }
                case "CLIENT_CREDIT" -> {
                    badge.setText("دين");
                    badge.setStyle("-fx-background-color: #E0F2FE; -fx-text-fill: #0284C7; -fx-font-weight: bold; -fx-padding: 3 10; -fx-background-radius: 6;");
                }
                default -> {
                    badge.setText("نقدي");
                    badge.setStyle("-fx-background-color: #ECFDF5; -fx-text-fill: #059669; -fx-font-weight: bold; -fx-padding: 3 10; -fx-background-radius: 6;");
                }
            }
            return new SimpleObjectProperty<>(badge);
        });

        // Credit file completion %
        colFilePct.setCellValueFactory(c -> {
            Integer pct = c.getValue().getCreditFileCompletionPct();
            Label badge = new Label();
            if (pct == null) {
                badge.setText("—");
                badge.setStyle("-fx-text-fill: #94A3B8;");
            } else {
                badge.setText(pct + "%");
                String color = pct >= 80 ? "#10B981" : (pct >= 50 ? "#0284C7" : "#EF4444");
                badge.setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold; -fx-font-size: 12px;");
            }
            return new SimpleObjectProperty<>(badge);
        });

        // Actions
        colAction.setCellValueFactory(c -> {
            CustomerItem cust = c.getValue();
            HBox box = new HBox(6);
            box.setAlignment(Pos.CENTER);
            box.setStyle("-fx-padding: 2;");

            Button btnProfile = new Button("الملف");
            btnProfile.setStyle("-fx-background-color: #EFF6FF; -fx-text-fill: #1E6BFF; -fx-font-weight: bold; -fx-padding: 4 10; -fx-background-radius: 6; -fx-cursor: hand;");
            btnProfile.setOnAction(e -> CustomerProfileDialog.show(cust, this::loadCustomers));

            Button btnHistory = new Button("كشف");
            btnHistory.setStyle("-fx-background-color: #F1F5F9; -fx-text-fill: #475569; -fx-padding: 4 10; -fx-background-radius: 6; -fx-cursor: hand;");
            btnHistory.setOnAction(e -> showTransactionHistory(cust));

            Button btnPay = new Button("تسديد");
            btnPay.setStyle("-fx-background-color: #ECFDF5; -fx-text-fill: #059669; -fx-font-weight: bold; -fx-padding: 4 10; -fx-background-radius: 6; -fx-cursor: hand;");
            btnPay.setOnAction(e -> handleCustomerPayment(cust));

            box.getChildren().addAll(btnProfile, btnHistory, btnPay);
            return new SimpleObjectProperty<>(box);
        });
    }

    private void applyFilters() {
        String search = txtSearch.getText() != null ? txtSearch.getText().trim().toLowerCase() : "";
        filteredList.setPredicate(c -> {
            // Type filter
            if (currentTypeFilter != null) {
                String type = c.getCustomerType() != null ? c.getCustomerType() : "CLIENT_COMPTANT";
                if (!currentTypeFilter.equals(type)) return false;
            }
            // Search filter
            if (search.isEmpty()) return true;
            boolean nameMatch = c.getName() != null && c.getName().toLowerCase().contains(search);
            boolean phoneMatch = c.getPhone1() != null && c.getPhone1().contains(search);
            return nameMatch || phoneMatch;
        });
    }

    @FXML public void filterAll() { currentTypeFilter = null; updateActiveFilter(btnFilterAll); applyFilters(); }
    @FXML public void filterCash() { currentTypeFilter = "CLIENT_COMPTANT"; updateActiveFilter(btnFilterCash); applyFilters(); }
    @FXML public void filterCredit() { currentTypeFilter = "CLIENT_CREDIT"; updateActiveFilter(btnFilterCredit); applyFilters(); }
    @FXML public void filterInstallment() { currentTypeFilter = "CLIENT_FACILITES"; updateActiveFilter(btnFilterInstallment); applyFilters(); }

    private void updateActiveFilter(Button active) {
        Button[] all = {btnFilterAll, btnFilterCash, btnFilterCredit, btnFilterInstallment};
        for (Button b : all) {
            if (b != null) b.getStyleClass().remove("tab-nav-btn-active");
        }
        if (active != null && !active.getStyleClass().contains("tab-nav-btn-active")) {
            active.getStyleClass().add("tab-nav-btn-active");
        }
    }

    @FXML
    public void loadCustomers() {
        ApiClient.getInstance().getAsync("/api/v1/customers?size=200", JsonNode.class)
                .thenAccept(node -> {
                    if (node != null && node.has("content")) {
                        List<CustomerItem> items = new ArrayList<>();
                        node.get("content").forEach(c -> {
                            try {
                                CustomerItem item = ApiClient.getInstance().getObjectMapper().treeToValue(c, CustomerItem.class);
                                items.add(item);
                            } catch (Exception e) {
                                log.warn("Parse customer failed: {}", e.getMessage());
                            }
                        });
                        Platform.runLater(() -> {
                            customerList.setAll(items);
                            applyFilters();
                        });
                    }
                }).exceptionally(ex -> {
                    log.error("Load customers failed: {}", ex.getMessage());
                    return null;
                });
    }

    @SuppressWarnings("unchecked")
    private void showTransactionHistory(CustomerItem customer) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("كشف حساب: " + customer.getName());
        dialog.setHeaderText("آخر 30 معاملة");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        TableView<Map<String, String>> table = new TableView<>();
        TableColumn<Map<String, String>, String> colDate = new TableColumn<>("التاريخ");
        colDate.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().get("date")));
        TableColumn<Map<String, String>, String> colType = new TableColumn<>("النوع");
        colType.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().get("type")));
        TableColumn<Map<String, String>, String> colAmount = new TableColumn<>("المبلغ");
        colAmount.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().get("amount")));
        TableColumn<Map<String, String>, String> colRef = new TableColumn<>("المرجع");
        colRef.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().get("ref")));
        table.getColumns().addAll(colDate, colType, colAmount, colRef);
        table.setPrefWidth(700);
        table.setPrefHeight(400);

        dialog.getDialogPane().setContent(table);
        ThemeManager.styleDialog(dialog);

        ApiClient.getInstance().getAsync("/api/v1/customers/" + customer.getId() + "/transactions?size=30", JsonNode.class)
                .thenAccept(node -> Platform.runLater(() -> {
                    ObservableList<Map<String, String>> rows = FXCollections.observableArrayList();
                    if (node != null && node.has("content")) {
                        node.get("content").forEach(tx -> {
                            Map<String, String> row = new HashMap<>();
                            String date = tx.path("createdAt").asText("");
                            row.put("date", date.length() >= 10 ? date.substring(0, 10) : date);
                            row.put("type", tx.path("transactionType").asText(""));
                            row.put("amount", tx.path("amount").asText("0"));
                            row.put("ref", tx.path("reference").asText(""));
                            rows.add(row);
                        });
                    }
                    table.setItems(rows);
                }));

        dialog.showAndWait();
    }

    @FXML
    private void handleAddNewCustomer() {
        Stage owner = txtSearch != null && txtSearch.getScene() != null
                ? (Stage) txtSearch.getScene().getWindow()
                : null;
        CustomerWizardDialog wizard = new CustomerWizardDialog(owner, (v) -> loadCustomers());
        wizard.show();
    }

    private void handleCustomerPayment(CustomerItem customer) {
        TextInputDialog dialog = new TextInputDialog("0.00");
        dialog.setTitle("تسديد دفعة");
        dialog.setHeaderText("العميل: " + customer.getName() + " | الرصيد الحالي: " + customer.getCreditBalance());
        dialog.setContentText("المبلغ:");
        ThemeManager.styleDialog(dialog);

        dialog.showAndWait().ifPresent(val -> {
            try {
                BigDecimal amount = new BigDecimal(val.trim());
                Map<String, Object> body = Map.of(
                        "amount", amount,
                        "paymentMethod", "CASH",
                        "note", "تسديد دفعة حساب زبون"
                );
                ApiClient.getInstance().postAsync("/api/v1/customers/" + customer.getId() + "/payments", body, Void.class)
                        .thenAccept(v -> Platform.runLater(this::loadCustomers))
                        .exceptionally(ex -> {
                            Platform.runLater(() -> {
                                Alert a = new Alert(Alert.AlertType.ERROR, "فشل: " + ex.getMessage(), ButtonType.OK);
                                ThemeManager.styleDialog(a);
                                a.showAndWait();
                            });
                            return null;
                        });
            } catch (Exception e) {
                Alert a = new Alert(Alert.AlertType.ERROR, "المبلغ غير صالح", ButtonType.OK);
                ThemeManager.styleDialog(a);
                a.showAndWait();
            }
        });
    }
}