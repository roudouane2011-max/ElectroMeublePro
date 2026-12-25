package com.electrofurniture.desktop.ui.credit;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.electrofurniture.desktop.model.CreditContractItem;
import com.electrofurniture.desktop.model.CustomerItem;
import com.fasterxml.jackson.databind.JsonNode;
import com.electrofurniture.desktop.core.i18n.I18n;
import com.electrofurniture.desktop.core.i18n.RtlUtil;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import com.electrofurniture.desktop.core.auth.UserSession;
import com.electrofurniture.desktop.model.InstallmentItem;
import com.electrofurniture.desktop.ui.customers.wizard.CustomerWizardDialog;
import javafx.scene.Scene;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import java.io.File;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

public class CreditInstallmentsController {

    private static final Logger log = LoggerFactory.getLogger(CreditInstallmentsController.class);

    // KPI Summary Labels
    @FXML private Label lblActiveCount;
    @FXML private Label lblOutstandingBalance;
    @FXML private Label lblDueTodayCount;
    @FXML private Label lblDueThisWeekCount;
    @FXML private Label lblOverdueCount;
    @FXML private Label lblCompletedCount;

    // Filter Buttons
    @FXML private Button btnFilterAll;
    @FXML private Button btnFilterActive;
    @FXML private Button btnFilterOverdue;
    @FXML private Button btnFilterCompleted;

    @FXML private TextField txtSearch;
    @FXML private TableView<CreditContractItem> tableContracts;
    @FXML private TableColumn<CreditContractItem, String> colContractNumber;
    @FXML private TableColumn<CreditContractItem, String> colCustomer;
    @FXML private TableColumn<CreditContractItem, String> colInstallmentPrice;
    @FXML private TableColumn<CreditContractItem, String> colDownPayment;
    @FXML private TableColumn<CreditContractItem, String> colFinanced;
    @FXML private TableColumn<CreditContractItem, String> colInstallmentAmount;
    @FXML private TableColumn<CreditContractItem, String> colRemaining;
    @FXML private TableColumn<CreditContractItem, Label> colStatus;
    @FXML private TableColumn<CreditContractItem, Label> colFilePct;
    @FXML private TableColumn<CreditContractItem, HBox> colActions;

    private final ObservableList<CreditContractItem> contractList = FXCollections.observableArrayList();
    private FilteredList<CreditContractItem> filteredContracts;
    private String currentFilterStatus = null;

    @FXML
    public void initialize() {
        setupTableColumns();
        setupSearchFilter();
        loadContracts();
    }

    private void setupTableColumns() {
        colContractNumber.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getContractNumber()));
        colCustomer.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCustomerName() + "\n" + c.getValue().getCustomerPhone()));

        colInstallmentPrice.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getInstallmentPrice().setScale(2, RoundingMode.HALF_UP) + " د.ج"));

        colDownPayment.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getDownPayment().setScale(2, RoundingMode.HALF_UP) + " د.ج"));

        colFinanced.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getFinancedAmount().setScale(2, RoundingMode.HALF_UP) + " د.ج"));

        colInstallmentAmount.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getInstallmentAmount().setScale(2, RoundingMode.HALF_UP) + " د.ج"));

        colRemaining.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getRemainingBalance().setScale(2, RoundingMode.HALF_UP) + " د.ج"));

        // Status Badge with Color
        colStatus.setCellValueFactory(c -> {
            String s = c.getValue().getStatus();
            Label badge = new Label(getStatusText(s));
            badge.getStyleClass().add("badge-pill");
            switch (s) {
                case "ACTIVE" -> badge.setStyle("-fx-background-color: #EFF6FF; -fx-text-fill: #1E6BFF; -fx-font-weight: bold; -fx-padding: 3 8; -fx-background-radius: 6;");
                case "PARTIALLY_PAID" -> badge.setStyle("-fx-background-color: #E0F2FE; -fx-text-fill: #0284C7; -fx-font-weight: bold; -fx-padding: 3 8; -fx-background-radius: 6;");
                case "OVERDUE" -> badge.setStyle("-fx-background-color: #FEE2E2; -fx-text-fill: #DC2626; -fx-font-weight: bold; -fx-padding: 3 8; -fx-background-radius: 6;");
                case "COMPLETED", "SETTLED_EARLY" -> badge.setStyle("-fx-background-color: #D1FAE5; -fx-text-fill: #059669; -fx-font-weight: bold; -fx-padding: 3 8; -fx-background-radius: 6;");
                case "CANCELLED" -> badge.setStyle("-fx-background-color: #F1F5F9; -fx-text-fill: #64748B; -fx-padding: 3 8; -fx-background-radius: 6;");
                default -> badge.setStyle("-fx-background-color: #F1F5F9; -fx-text-fill: #475569; -fx-padding: 3 8;");
            }
            return new SimpleObjectProperty<>(badge);
        });

        // Credit File Completion %
        colFilePct.setCellValueFactory(c -> {
            int pct = c.getValue().getCreditFileCompletionPct();
            Label lbl = new Label(pct + "%");
            String color = pct >= 75 ? "#10B981" : (pct >= 40 ? "#0284C7" : "#EF4444");
            lbl.setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold; -fx-font-size: 11px;");
            return new SimpleObjectProperty<>(lbl);
        });

        // Action Buttons: Pay, Schedule/Contract, Early Settlement, Print
        colActions.setCellValueFactory(c -> {
            CreditContractItem item = c.getValue();
            HBox box = new HBox(6);
            box.setAlignment(Pos.CENTER);

            Button btnPay = new Button("تسديد");
            btnPay.setStyle("-fx-background-color: #1E6BFF; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 4 10; -fx-background-radius: 6; -fx-cursor: hand;");
            btnPay.setDisable("COMPLETED".equals(item.getStatus()) || "CANCELLED".equals(item.getStatus()) || "SETTLED_EARLY".equals(item.getStatus()));
            btnPay.setOnAction(e -> openPaymentDialog(item));

            Button btnDetails = new Button("العقد");
            btnDetails.setStyle("-fx-background-color: #F1F5F9; -fx-text-fill: #1E293B; -fx-padding: 4 8; -fx-background-radius: 6; -fx-cursor: hand;");
            btnDetails.setOnAction(e -> {
                ApiClient.getInstance().getAsync("/api/v1/credit-contracts/" + item.getId() + "/installments")
                        .thenAccept(res -> {
                            List<InstallmentItem> schedule = new ArrayList<>();
                            if (res != null && res.isArray()) {
                                for (JsonNode n : res) {
                                    InstallmentItem inst = new InstallmentItem();
                                    if (n.hasNonNull("id")) inst.setId(UUID.fromString(n.path("id").asText()));
                                    inst.setInstallmentNumber(n.path("installmentNumber").asInt(1));
                                    if (n.hasNonNull("dueDate")) inst.setDueDate(LocalDate.parse(n.path("dueDate").asText()));
                                    inst.setAmountDue(new BigDecimal(n.path("amountDue").asText("0")));
                                    inst.setAmountPaid(new BigDecimal(n.path("amountPaid").asText("0")));
                                    inst.setStatus(n.path("status").asText("PENDING_DUE"));
                                    if (n.hasNonNull("paidAt")) inst.setPaidAt(LocalDate.parse(n.path("paidAt").asText()));
                                    schedule.add(inst);
                                }
                            }
                            item.setSchedule(schedule);
                            Platform.runLater(() -> CreditDocumentPrintHelper.showInstallmentSchedule(item));
                        }).exceptionally(ex -> {
                            Platform.runLater(() -> CreditDocumentPrintHelper.showInstallmentSchedule(item));
                            return null;
                        });
            });

            Button btnPrintDoc = new Button("🖨");
            btnPrintDoc.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; -fx-padding: 4 8; -fx-background-radius: 6; -fx-cursor: hand;");
            btnPrintDoc.setOnAction(e -> CreditDocumentPrintHelper.showContractDocument(item));

            MenuButton btnMore = new MenuButton("⋯");
            btnMore.setStyle("-fx-background-color: transparent; -fx-cursor: hand;");
            MenuItem itemSettle = new MenuItem(I18n.isRtl() ? "تسوية مبكرة" : "Remboursement anticipé");
            itemSettle.setOnAction(e -> openEarlySettlementDialog(item));
            MenuItem itemCancel = new MenuItem(I18n.isRtl() ? "إلغاء العقد" : "Annuler contrat");
            itemCancel.setOnAction(e -> handleCancelContract(item));
            btnMore.getItems().addAll(itemSettle, itemCancel);

            box.getChildren().addAll(btnPay, btnDetails, btnPrintDoc, btnMore);
            return new SimpleObjectProperty<>(box);
        });

        filteredContracts = new FilteredList<>(contractList, p -> true);
        tableContracts.setItems(filteredContracts);
    }

    private void setupSearchFilter() {
        if (txtSearch != null) {
            txtSearch.textProperty().addListener((obs, oldV, newV) -> applyFilters());
        }
    }

    private void applyFilters() {
        String search = txtSearch != null ? txtSearch.getText().trim().toLowerCase() : "";
        filteredContracts.setPredicate(item -> {
            // Status filter
            if (currentFilterStatus != null) {
                if ("ACTIVE".equals(currentFilterStatus) && !"ACTIVE".equals(item.getStatus()) && !"PARTIALLY_PAID".equals(item.getStatus())) {
                    return false;
                }
                if ("OVERDUE".equals(currentFilterStatus) && !"OVERDUE".equals(item.getStatus())) {
                    return false;
                }
                if ("COMPLETED".equals(currentFilterStatus) && !"COMPLETED".equals(item.getStatus()) && !"SETTLED_EARLY".equals(item.getStatus())) {
                    return false;
                }
            }

            // Text search
            if (search.isEmpty()) return true;
            boolean matchesNo = item.getContractNumber() != null && item.getContractNumber().toLowerCase().contains(search);
            boolean matchesName = item.getCustomerName() != null && item.getCustomerName().toLowerCase().contains(search);
            boolean matchesPhone = item.getCustomerPhone() != null && item.getCustomerPhone().contains(search);
            return matchesNo || matchesName || matchesPhone;
        });
    }

    @FXML
    public void loadContracts() {
        ApiClient.getInstance().getAsync("/api/v1/credit-contracts?size=100")
                .thenAccept(resp -> {
                    if (resp != null && resp.has("content")) {
                        List<CreditContractItem> items = new ArrayList<>();
                        for (JsonNode n : resp.get("content")) {
                            CreditContractItem c = new CreditContractItem();
                            c.setId(UUID.fromString(n.path("id").asText()));
                            c.setContractNumber(n.path("contractNumber").asText());
                            c.setCustomerId(UUID.fromString(n.path("customerId").asText()));
                            c.setCustomerName(n.path("customerName").asText());
                            c.setCustomerPhone(n.path("customerPhone").asText());
                            c.setStatus(n.path("status").asText());
                            c.setCashPrice(new BigDecimal(n.path("cashPrice").asText("0")));
                            c.setInstallmentPrice(new BigDecimal(n.path("installmentPrice").asText("0")));
                            c.setDownPayment(new BigDecimal(n.path("downPayment").asText("0")));
                            c.setFinancedAmount(new BigDecimal(n.path("financedAmount").asText("0")));
                            c.setRemainingBalance(new BigDecimal(n.path("remainingBalance").asText("0")));
                            c.setInstallmentAmount(new BigDecimal(n.path("installmentAmount").asText("0")));
                            c.setNumInstallments(n.path("numInstallments").asInt(12));
                            c.setCreditFileCompletionPct(n.path("creditFileCompletionPct").asInt(0));
                            c.setGracePeriodDays(n.path("gracePeriodDays").asInt(3));
                            if (n.hasNonNull("firstDueDate")) {
                                c.setFirstDueDate(LocalDate.parse(n.path("firstDueDate").asText()));
                            }
                            items.add(c);
                        }
                        Platform.runLater(() -> {
                            contractList.setAll(items);
                            applyFilters();
                        });
                    }
                }).exceptionally(ex -> {
                    log.error("Failed to load contracts: {}", ex.getMessage());
                    return null;
                });

        // Load Dashboard stats (Section 23)
        ApiClient.getInstance().getAsync("/api/v1/credit-contracts/dashboard-stats")
                .thenAccept(resp -> {
                    if (resp != null) {
                        long active = resp.path("activeContractsCount").asLong(0);
                        BigDecimal outstanding = new BigDecimal(resp.path("totalOutstandingBalance").asText("0"));
                        long dueToday = resp.path("dueTodayCount").asLong(0);
                        long dueWeek = resp.path("dueThisWeekCount").asLong(0);
                        long overdue = resp.path("overdueCount").asLong(0);
                        long completed = resp.path("completedContractsCount").asLong(0);

                        Platform.runLater(() -> {
                            if (lblActiveCount != null) lblActiveCount.setText(String.valueOf(active));
                            if (lblOutstandingBalance != null) lblOutstandingBalance.setText(outstanding.setScale(2, RoundingMode.HALF_UP).toString());
                            if (lblDueTodayCount != null) lblDueTodayCount.setText(String.valueOf(dueToday));
                            if (lblDueThisWeekCount != null) lblDueThisWeekCount.setText(String.valueOf(dueWeek));
                            if (lblOverdueCount != null) lblOverdueCount.setText(String.valueOf(overdue));
                            if (lblCompletedCount != null) lblCompletedCount.setText(String.valueOf(completed));
                        });
                    }
                }).exceptionally(ex -> {
                    log.error("Failed to load dashboard stats: {}", ex.getMessage());
                    return null;
                });
    }

    @FXML
    public void filterAll() {
        currentFilterStatus = null;
        updateActiveFilterTab(btnFilterAll);
        applyFilters();
    }

    @FXML
    public void filterActive() {
        currentFilterStatus = "ACTIVE";
        updateActiveFilterTab(btnFilterActive);
        applyFilters();
    }

    @FXML
    public void filterOverdue() {
        currentFilterStatus = "OVERDUE";
        updateActiveFilterTab(btnFilterOverdue);
        applyFilters();
    }

    @FXML
    public void filterCompleted() {
        currentFilterStatus = "COMPLETED";
        updateActiveFilterTab(btnFilterCompleted);
        applyFilters();
    }

    @FXML
    public void filterDueToday() {
        currentFilterStatus = null;
        if (txtSearch != null) txtSearch.setText("");
        applyFilters();
    }

    @FXML
    public void filterDueWeek() {
        currentFilterStatus = null;
        if (txtSearch != null) txtSearch.setText("");
        applyFilters();
    }

    private void updateActiveFilterTab(Button activeBtn) {
        Button[] btns = {btnFilterAll, btnFilterActive, btnFilterOverdue, btnFilterCompleted};
        for (Button b : btns) {
            if (b != null) b.getStyleClass().remove("tab-nav-btn-active");
        }
        if (activeBtn != null && !activeBtn.getStyleClass().contains("tab-nav-btn-active")) {
            activeBtn.getStyleClass().add("tab-nav-btn-active");
        }
    }

    // Modal: Record Payment
    private void openPaymentDialog(CreditContractItem contract) {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setTitle("تسديد قسط / دفعة مالية");
        dialog.setHeaderText("عقد رقم: " + contract.getContractNumber() + " (" + contract.getCustomerName() + ")");

        ButtonType btnPayType = new ButtonType("تأكيد الدفع", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnPayType, ButtonType.CANCEL);
        ThemeManager.styleDialog(dialog);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(18));

        TextField txtAmount = new TextField(contract.getInstallmentAmount().setScale(2, RoundingMode.HALF_UP).toString());
        ComboBox<String> cbMethod = new ComboBox<>();
        setupPaymentMethodCombo(cbMethod);
        cbMethod.getItems().addAll("CASH", "CARD", "CCP_TRANSFER", "BANK_TRANSFER");
        cbMethod.setValue("CASH");

        Label lblRemaining = new Label("الرصيد المتبقي الإجمالي: " + contract.getRemainingBalance() + " د.ج");
        lblRemaining.setStyle("-fx-font-weight: bold; -fx-text-fill: #1E6BFF;");

        // CCP Section (Visible only when CCP is selected)
        VBox boxCcpDetails = new VBox(8);
        boxCcpDetails.setStyle("-fx-background-color: #EFF6FF; -fx-border-color: #BFDBFE; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 12;");
        boxCcpDetails.setVisible(false);
        boxCcpDetails.setManaged(false);

        Label lblCcpAccountInfo = new Label("بيانات حساب CCP للمحل: جار التحميل...");
        lblCcpAccountInfo.setStyle("-fx-font-weight: bold; -fx-text-fill: #1D4ED8; -fx-font-size: 11.5px;");

        ApiClient.getInstance().getAsync("/api/v1/settings").thenAccept(s -> {
            if (s != null) {
                String ccpAcc = s.path("ccpAccountNumber").asText("—");
                String ccpKey = s.path("ccpKey").asText("—");
                String ccpRip = s.path("ccpRip").asText("");
                String ccpHolder = s.path("ccpAccountHolder").asText("");
                Platform.runLater(() -> {
                    lblCcpAccountInfo.setText("حساب CCP: " + ccpAcc + " | المفتاح: " + ccpKey 
                            + (!ccpHolder.isBlank() ? " | " + ccpHolder : "")
                            + (!ccpRip.isBlank() ? "\nRIP: " + ccpRip : ""));
                });
            }
        });

        TextField txtTransferRef = new TextField();
        txtTransferRef.setPromptText("رقم مرجع الحوالة أو وصل البريد (Reference) *");

        DatePicker dpTransferDate = new DatePicker(LocalDate.now());

        final String[] attachedSlipPath = new String[]{null};
        Label lblSlipName = new Label("لم يتم إرفاق وصل");
        lblSlipName.setStyle("-fx-text-fill: #64748B; -fx-font-size: 11px;");
        Button btnAttach = new Button("📎 إرفاق وصل التحويل");
        btnAttach.setStyle("-fx-background-color: white; -fx-border-color: #CBD5E1; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 4 10; -fx-cursor: hand;");
        btnAttach.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("اختر صورة أو ملف وصل تحويل CCP");
            chooser.getExtensionFilters().addAll(
                    new FileChooser.ExtensionFilter("Image Files / PDF", "*.png", "*.jpg", "*.jpeg", "*.pdf")
            );
            Stage st = (Stage) dialog.getDialogPane().getScene().getWindow();
            File f = chooser.showOpenDialog(st);
            if (f != null) {
                attachedSlipPath[0] = f.getAbsolutePath();
                lblSlipName.setText(f.getName());
                lblSlipName.setStyle("-fx-text-fill: #10B981; -fx-font-weight: bold; -fx-font-size: 11px;");
            }
        });
        HBox slipBox = new HBox(8, btnAttach, lblSlipName);
        slipBox.setAlignment(Pos.CENTER_LEFT);

        Label lblCcpWarning = new Label("⚠️ تنبيه: لا يتم خصم المبلغ من رصيد العقد فوراً، بل تُسجل الدفعة كـ «قيد التحقق» حتى يؤكد المسؤول استلام الأموال في حساب CCP.");
        lblCcpWarning.setWrapText(true);
        lblCcpWarning.setStyle("-fx-font-size: 11px; -fx-text-fill: #B45309;");

        boxCcpDetails.getChildren().addAll(lblCcpAccountInfo, new Label("رقم مرجع التحويل *:"), txtTransferRef, 
                new Label("تاريخ التحويل البريدي:"), dpTransferDate, 
                new Label("صورة وصل العملية:"), slipBox, lblCcpWarning);

        cbMethod.valueProperty().addListener((obs, oldV, method) -> {
            boolean isCcp = "CCP_TRANSFER".equals(method);
            boxCcpDetails.setVisible(isCcp);
            boxCcpDetails.setManaged(isCcp);
        });

        grid.addRow(0, new Label("الرصيد المتبقي:"), lblRemaining);
        grid.addRow(1, new Label("مبلغ الدفعة (دج) *:"), txtAmount);
        grid.addRow(2, new Label("طريقة الدفع:"), cbMethod);
        grid.addRow(3, new Label("تفاصيل CCP:"), boxCcpDetails);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == btnPayType) {
                try {
                    BigDecimal amount = new BigDecimal(txtAmount.getText().trim());
                    String method = cbMethod.getValue();

                    Map<String, Object> req = new HashMap<>();
                    req.put("amount", amount);
                    req.put("paymentMethod", method);

                    if ("CCP_TRANSFER".equals(method)) {
                        String ref = txtTransferRef.getText().trim();
                        if (ref.isEmpty()) {
                            showAlert("بيانات ناقصة", "يرجى كتابة رقم مرجع التحويل البريدي (Reference)");
                            return false;
                        }
                        req.put("transferReference", ref);
                        if (dpTransferDate.getValue() != null) {
                            req.put("transferDate", dpTransferDate.getValue().toString());
                        }
                        if (attachedSlipPath[0] != null) {
                            req.put("slipPath", attachedSlipPath[0]);
                        }
                    }

                    ApiClient.getInstance().postAsync("/api/v1/credit-contracts/" + contract.getId() + "/payments", req)
                            .thenAccept(resp -> Platform.runLater(() -> {
                                loadContracts();
                                if ("CCP_TRANSFER".equals(method)) {
                                    showAlert("تم تسجيل الدفعة", "✅ تم تسجيل تحويل CCP بنجاح.\nالدفعة قيد التحقق (PENDING_VERIFICATION) حالياً، وستُعتمد بالرصيد فور تأكيد المحاسب أو المدير استلام الحوالة.");
                                } else {
                                    String receiptNo = "REC-" + System.currentTimeMillis() % 100000;
                                    CreditDocumentPrintHelper.showPaymentReceipt(contract, amount, method, receiptNo);
                                }
                            })).exceptionally(ex -> {
                                Platform.runLater(() -> showAlert("خطأ", "فشل تسجيل الدفعة: " + ex.getMessage()));
                                return null;
                            });
                    return true;
                } catch (Exception e) {
                    showAlert("خطأ", "المبلغ المدخل غير صالح");
                    return false;
                }
            }
            return false;
        });

        dialog.showAndWait();
    }

    // Modal: Early Settlement
    private void openEarlySettlementDialog(CreditContractItem contract) {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setTitle("تسوية مبكرة كاملة");
        dialog.setHeaderText("سداد كامل الرصيد المتبقي للعقد: " + contract.getContractNumber());

        ButtonType btnConfirm = new ButtonType("تأكيد التسوية المبكرة", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnConfirm, ButtonType.CANCEL);
        ThemeManager.styleDialog(dialog);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(18));

        Label lblTotalRemaining = new Label(contract.getRemainingBalance() + " د.ج");
        lblTotalRemaining.setStyle("-fx-font-weight: bold; -fx-text-fill: #1E6BFF; -fx-font-size: 14px;");

        TextField txtDiscount = new TextField("0.00");
        ComboBox<String> cbMethod = new ComboBox<>();
        setupPaymentMethodCombo(cbMethod);
        cbMethod.getItems().addAll("CASH", "BANK_TRANSFER", "CARD");
        cbMethod.setValue("CASH");

        grid.addRow(0, new Label("إجمالي الرصيد المتبقي:"), lblTotalRemaining);
        grid.addRow(1, new Label("خصم السداد المبكر (دج):"), txtDiscount);
        grid.addRow(2, new Label("طريقة الدفع:"), cbMethod);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == btnConfirm) {
                try {
                    BigDecimal discount = new BigDecimal(txtDiscount.getText().trim());
                    Map<String, Object> req = Map.of(
                            "discountAmount", discount,
                            "paymentMethod", cbMethod.getValue(),
                            "notes", "Early full settlement"
                    );
                    ApiClient.getInstance().postAsync("/api/v1/credit-contracts/" + contract.getId() + "/settle-early", req)
                            .thenAccept(resp -> Platform.runLater(() -> {
                                loadContracts();
                                showAlert("نجاح", "تمت التسوية المبكرة وإغلاق العقد بنجاح");
                            })).exceptionally(ex -> {
                                Platform.runLater(() -> showAlert("خطأ", "فشل التسوية المبكرة: " + ex.getMessage()));
                                return null;
                            });
                    return true;
                } catch (Exception e) {
                    showAlert("خطأ", "قيمة الخصم غير صالحة");
                    return false;
                }
            }
            return false;
        });

        dialog.showAndWait();
    }

    private void handleCancelContract(CreditContractItem contract) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("إلغاء عقد التقسيط");
        dialog.setHeaderText("هل أنت متأكد من إلغاء العقد رقم: " + contract.getContractNumber() + "؟");
        dialog.setContentText("سبب الإلغاء (إجباري):");
        ThemeManager.styleDialog(dialog);

        dialog.showAndWait().ifPresent(reason -> {
            if (!reason.trim().isEmpty()) {
                ApiClient.getInstance().postAsync("/api/v1/credit-contracts/" + contract.getId() + "/cancel",
                                Map.of("reason", reason))
                        .thenAccept(resp -> Platform.runLater(() -> {
                            loadContracts();
                            showAlert("تم الإلغاء", "تم إلغاء العقد وعكس الرصيد المتبقي بنجاح");
                        })).exceptionally(ex -> {
                            Platform.runLater(() -> showAlert("خطأ", "تعذر إلغاء العقد: " + ex.getMessage()));
                            return null;
                        });
            }
        });
    }

    // Modal: New Credit Contract (Section 7, 8, 9, 10)
    @FXML
    public void handleNewContract() {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setTitle("إنشاء عقد تقسيط جديد");
        dialog.setHeaderText("بيانات عقد التقسيط وحساب الأقساط");

        ButtonType btnSave = new ButtonType("إنشاء العقد واعتماد الجدول", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnSave, ButtonType.CANCEL);
        ThemeManager.styleDialog(dialog);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        ComboBox<CustomerItem> cbCustomer = new ComboBox<>();
        cbCustomer.setPrefWidth(260);

        // Load customers into combo
        Runnable reloadCustomers = () -> {
            ApiClient.getInstance().getAsync("/api/v1/customers?size=200")
                    .thenAccept(resp -> {
                        if (resp != null && resp.has("content")) {
                            List<CustomerItem> custs = new ArrayList<>();
                            for (JsonNode n : resp.get("content")) {
                                CustomerItem c = new CustomerItem();
                                c.setId(UUID.fromString(n.path("id").asText()));
                                c.setName(n.path("name").asText());
                                c.setPhone1(n.path("phone1").asText());
                                c.setCreditLimit(new BigDecimal(n.path("creditLimit").asText("0")));
                                c.setCreditBalance(new BigDecimal(n.path("creditBalance").asText("0")));
                                custs.add(c);
                            }
                            Platform.runLater(() -> cbCustomer.getItems().setAll(custs));
                        }
                    });
        };
        reloadCustomers.run();

        Label lblCustomerVerification = new Label("اختر عميلاً لعرض الائتمان");
        lblCustomerVerification.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");

        // Button to add new customer directly without losing current contract inputs
        Button btnAddCustomer = new Button("➕ عميل جديد");
        btnAddCustomer.setStyle("-fx-background-color: #0284C7; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 6 12; -fx-background-radius: 6; -fx-cursor: hand;");
        btnAddCustomer.setOnAction(e -> {
            Stage ownerStage = null;
            if (dialog != null && dialog.getDialogPane() != null && dialog.getDialogPane().getScene() != null
                    && dialog.getDialogPane().getScene().getWindow() instanceof Stage s) {
                ownerStage = s;
            } else if (tableContracts != null && tableContracts.getScene() != null
                    && tableContracts.getScene().getWindow() instanceof Stage s) {
                ownerStage = s;
            }
            CustomerWizardDialog wizard = new CustomerWizardDialog(ownerStage, (newCust) -> {
                if (newCust != null) {
                    cbCustomer.getItems().add(newCust);
                    cbCustomer.setValue(newCust);
                    lblCustomerVerification.setText(String.format("سقف الائتمان: %s د.ج | الديون الحالية: %s د.ج",
                            newCust.getCreditLimit(), newCust.getCreditBalance()));
                }
            }, true);
            wizard.show();
        });

        HBox customerBox = new HBox(8, cbCustomer, btnAddCustomer);
        customerBox.setAlignment(Pos.CENTER_LEFT);

        TextField txtCashPrice = new TextField("300000");
        ComboBox<String> cbPricingRule = new ComboBox<>();
        setupPricingRuleCombo(cbPricingRule);
        cbPricingRule.getItems().addAll("PERCENTAGE_INCREASE", "FIXED_INCREASE", "NO_INCREASE");
        cbPricingRule.setValue("PERCENTAGE_INCREASE");

        TextField txtIncrease = new TextField("15.00");
        TextField txtDownPayment = new TextField("60000");
        ComboBox<Integer> cbDuration = new ComboBox<>();
        cbDuration.getItems().addAll(3, 6, 9, 12, 18, 24);
        cbDuration.setValue(12);

        DatePicker dpFirstDue = new DatePicker(LocalDate.now().plusMonths(1));

        Label lblFinancedPreview = new Label("المبلغ المقسط: 285,000 د.ج — القسط الشهري: 23,750 د.ج");
        lblFinancedPreview.setStyle("-fx-font-weight: bold; -fx-text-fill: #1E6BFF; -fx-font-size: 12px;");

        // Map holding duration rates from backend settings
        final Map<Integer, BigDecimal> durationRates = new HashMap<>();
        final BigDecimal[] minDownPaymentPct = new BigDecimal[]{new BigDecimal("20.00")};

        ApiClient.getInstance().getAsync("/api/v1/settings").thenAccept(s -> {
            if (s != null) {
                durationRates.put(3, new BigDecimal(s.path("rate3m").asText("5.00")));
                durationRates.put(6, new BigDecimal(s.path("rate6m").asText("8.00")));
                durationRates.put(12, new BigDecimal(s.path("rate12m").asText("15.00")));
                durationRates.put(24, new BigDecimal(s.path("rate24m").asText("25.00")));
                if (s.hasNonNull("minDownPaymentPercent")) {
                    minDownPaymentPct[0] = new BigDecimal(s.path("minDownPaymentPercent").asText("20.00"));
                }
                Platform.runLater(() -> {
                    int d = cbDuration.getValue() != null ? cbDuration.getValue() : 12;
                    if (durationRates.containsKey(d)) {
                        txtIncrease.setText(durationRates.get(d).toString());
                    }
                });
            }
        });

        // Dynamic Calculation Listener
        Runnable calcFinanced = () -> {
            try {
                BigDecimal cash = new BigDecimal(txtCashPrice.getText().trim());
                String rule = cbPricingRule.getValue();
                BigDecimal inc = BigDecimal.ZERO;
                if ("PERCENTAGE_INCREASE".equals(rule)) {
                    BigDecimal pct = new BigDecimal(txtIncrease.getText().trim());
                    inc = cash.multiply(pct).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
                } else if ("FIXED_INCREASE".equals(rule)) {
                    inc = new BigDecimal(txtIncrease.getText().trim());
                }
                BigDecimal total = cash.add(inc);
                BigDecimal down = new BigDecimal(txtDownPayment.getText().trim());
                BigDecimal financed = total.subtract(down).max(BigDecimal.ZERO);
                int dur = cbDuration.getValue() != null ? cbDuration.getValue() : 12;
                BigDecimal monthly = financed.divide(BigDecimal.valueOf(dur), 2, RoundingMode.HALF_UP);

                BigDecimal minRequiredDown = total.multiply(minDownPaymentPct[0]).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
                String downCheck = down.compareTo(minRequiredDown) >= 0 ? "✅ الدفعة الأولى كافية" : "⚠️ أقل من الحد الأدنى (" + minDownPaymentPct[0] + "% = " + minRequiredDown + " دج)";

                lblFinancedPreview.setText(String.format("إجمالي التقسيط: %s د.ج | الممول: %s د.ج | القسط الشهري: %s د.ج\n(%s)",
                        total, financed, monthly, downCheck));
            } catch (Exception ignored) {}
        };

        txtCashPrice.textProperty().addListener((o, ov, nv) -> calcFinanced.run());
        txtIncrease.textProperty().addListener((o, ov, nv) -> calcFinanced.run());
        txtDownPayment.textProperty().addListener((o, ov, nv) -> calcFinanced.run());
        cbPricingRule.valueProperty().addListener((o, ov, nv) -> calcFinanced.run());
        cbDuration.valueProperty().addListener((o, ov, dur) -> {
            if (dur != null && durationRates.containsKey(dur)) {
                txtIncrease.setText(durationRates.get(dur).toString());
            }
            calcFinanced.run();
        });

        cbCustomer.valueProperty().addListener((obs, oldV, cust) -> {
            if (cust != null) {
                lblCustomerVerification.setText(String.format("سقف الائتمان: %s د.ج | الديون الحالية: %s د.ج",
                        cust.getCreditLimit(), cust.getCreditBalance()));
            }
        });

        // Guarantor
        TextField txtGuarantorName = new TextField();
        txtGuarantorName.setPromptText("اسم الضامن (اختياري)");
        TextField txtGuarantorPhone = new TextField();
        txtGuarantorPhone.setPromptText("هاتف الضامن");

        CheckBox chkOverrideLimit = new CheckBox("تجاوز سقف الائتمان بترخيص من الإدارة");

        grid.addRow(0, new Label("العميل *:"), customerBox);
        grid.addRow(1, new Label("حالة العميل:"), lblCustomerVerification);
        grid.addRow(2, new Label("سعر البيع نقداً (دج) *:"), txtCashPrice);
        grid.addRow(3, new Label("طريقة التسعير:"), cbPricingRule);
        grid.addRow(4, new Label("الزيادة (نسبة % أو مبلغ ثابت):"), txtIncrease);
        grid.addRow(5, new Label("الدفعة الأولى (دج) *:"), txtDownPayment);
        grid.addRow(6, new Label("مدة التقسيط (أشهر) *:"), cbDuration);
        grid.addRow(7, new Label("تاريخ أول استحقاق *:"), dpFirstDue);
        grid.addRow(8, new Label("معاينة الحساب:"), lblFinancedPreview);
        grid.addRow(9, new Label("الضامن:"), new HBox(6, txtGuarantorName, txtGuarantorPhone));
        grid.addRow(10, new Label("ترخيص الإدارة:"), chkOverrideLimit);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == btnSave) {
                CustomerItem cust = cbCustomer.getValue();
                if (cust == null) {
                    showAlert("خطأ", "يرجى اختيار العميل أو إضافة عميل جديد");
                    return false;
                }
                try {
                    Map<String, Object> req = new HashMap<>();
                    req.put("customerId", cust.getId());
                    req.put("cashPrice", new BigDecimal(txtCashPrice.getText().trim()));
                    req.put("pricingRule", cbPricingRule.getValue());
                    BigDecimal incVal = new BigDecimal(txtIncrease.getText().trim());
                    req.put("increaseAmount", incVal);
                    req.put("appliedRatePct", incVal);
                    req.put("rateDurationMonths", cbDuration.getValue());
                    req.put("downPayment", new BigDecimal(txtDownPayment.getText().trim()));
                    req.put("numInstallments", cbDuration.getValue());
                    req.put("frequency", "MONTHLY");
                    req.put("firstDueDate", dpFirstDue.getValue().toString());
                    req.put("overrideLimit", chkOverrideLimit.isSelected());
                    if (chkOverrideLimit.isSelected()) {
                        req.put("overrideReason", "مدير المتجر منح الموافقة");
                    }
                    if (!txtGuarantorName.getText().trim().isEmpty()) {
                        req.put("guarantor", Map.of(
                                "name", txtGuarantorName.getText().trim(),
                                "phone", txtGuarantorPhone.getText().trim()
                        ));
                    }

                    ApiClient.getInstance().postAsync("/api/v1/credit-contracts", req)
                            .thenAccept(resp -> Platform.runLater(() -> {
                                loadContracts();
                                showAlert("نجاح", "تم إنشاء عقد التقسيط بنجاح مع تجميد نسبة المدة المعتمدة!");
                            })).exceptionally(ex -> {
                                Platform.runLater(() -> showAlert("خطأ", "فشل إنشاء العقد: " + ex.getMessage()));
                                return null;
                            });
                    return true;
                } catch (Exception ex) {
                    showAlert("خطأ", "البيانات المالية غير صحيحة: " + ex.getMessage());
                    return false;
                }
            }
            return false;
        });

        dialog.showAndWait();
    }

    // Modal: Review Pending CCP Payments (Requirement 5)
    @FXML
    public void handleOpenCcpVerifications() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("تدقيق واعتماد مدفوعات CCP");
        dialog.setHeaderText("قائمة حوالات بريد الجزائر (CCP) قيد المراجعة والتحقق");

        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        ThemeManager.styleDialog(dialog);

        VBox content = new VBox(12);
        content.setPadding(new Insets(16));
        content.setPrefWidth(720);

        TableView<Map<String, Object>> tbl = new TableView<>();
        tbl.setPrefHeight(320);

        TableColumn<Map<String, Object>, String> colContract = new TableColumn<>("رقم العقد");
        colContract.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().get("contractNumber"))));
        colContract.setPrefWidth(120);

        TableColumn<Map<String, Object>, String> colCustomer = new TableColumn<>("العميل والهاتف");
        colCustomer.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().get("customerName") + "\n" + c.getValue().get("customerPhone")
        ));
        colCustomer.setPrefWidth(160);

        TableColumn<Map<String, Object>, String> colAmount = new TableColumn<>("المبلغ (دج)");
        colAmount.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().get("amount") + " د.ج"));
        colAmount.setPrefWidth(100);

        TableColumn<Map<String, Object>, String> colRef = new TableColumn<>("مرجع التحويل");
        colRef.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().get("transferReference"))));
        colRef.setPrefWidth(130);

        TableColumn<Map<String, Object>, String> colDate = new TableColumn<>("تاريخ التحويل");
        colDate.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().get("transferDate"))));
        colDate.setPrefWidth(100);

        TableColumn<Map<String, Object>, HBox> colActions = new TableColumn<>("الإجراء");
        colActions.setPrefWidth(170);
        colActions.setCellValueFactory(c -> {
            Map<String, Object> row = c.getValue();
            UUID paymentId = UUID.fromString(row.get("paymentId").toString());

            Button btnApprove = new Button("✅ اعتماد");
            btnApprove.setStyle("-fx-background-color: #10B981; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 4 8; -fx-background-radius: 6; -fx-cursor: hand;");
            btnApprove.setOnAction(e -> {
                ApiClient.getInstance().postAsync("/api/v1/credit-contracts/ccp-verifications/" + paymentId, Map.of("approved", true))
                        .thenAccept(r -> Platform.runLater(() -> {
                            showAlert("تم الاعتماد", "✅ تم اعتماد الدفعة وخصمها من رصيد العقد وتسجيل قيد المحاسبة SCF بنجاح!");
                            loadContracts();
                            dialog.close();
                        })).exceptionally(ex -> {
                            Platform.runLater(() -> showAlert("خطأ", "فشل اعتماد الدفعة: " + ex.getMessage()));
                            return null;
                        });
            });

            Button btnReject = new Button("❌ رفض");
            btnReject.setStyle("-fx-background-color: #EF4444; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 4 8; -fx-background-radius: 6; -fx-cursor: hand;");
            btnReject.setOnAction(e -> {
                TextInputDialog reasonDlg = new TextInputDialog();
                reasonDlg.setTitle("رفض تحويل CCP");
                reasonDlg.setHeaderText("سبب رفض العملية (مثال: لم يصل المبلغ / المرجع غير مطابق):");
                ThemeManager.styleDialog(reasonDlg);
                reasonDlg.showAndWait().ifPresent(reason -> {
                    ApiClient.getInstance().postAsync("/api/v1/credit-contracts/ccp-verifications/" + paymentId,
                                    Map.of("approved", false, "rejectionReason", reason))
                            .thenAccept(r -> Platform.runLater(() -> {
                                showAlert("تم الرفض", "تم رفض الدفعة وإعادة حالة القسط للجدول.");
                                loadContracts();
                                dialog.close();
                            })).exceptionally(ex -> {
                                Platform.runLater(() -> showAlert("خطأ", "فشل رفض الدفعة: " + ex.getMessage()));
                                return null;
                            });
                });
            });

            HBox b = new HBox(6, btnApprove, btnReject);
            b.setAlignment(Pos.CENTER);
            return new SimpleObjectProperty<>(b);
        });

        tbl.getColumns().addAll(colContract, colCustomer, colAmount, colRef, colDate, colActions);

        // Fetch pending verifications
        ApiClient.getInstance().getAsync("/api/v1/credit-contracts/ccp-verifications")
                .thenAccept(res -> {
                    List<Map<String, Object>> rows = new ArrayList<>();
                    if (res != null && res.isArray()) {
                        for (JsonNode n : res) {
                            Map<String, Object> m = new HashMap<>();
                            m.put("paymentId", n.path("paymentId").asText());
                            m.put("contractNumber", n.path("contractNumber").asText());
                            m.put("customerName", n.path("customerName").asText());
                            m.put("customerPhone", n.path("customerPhone").asText());
                            m.put("amount", n.path("amount").asText());
                            m.put("transferReference", n.path("transferReference").asText());
                            m.put("transferDate", n.path("transferDate").asText());
                            m.put("slipPath", n.path("slipPath").asText(""));
                            rows.add(m);
                        }
                    }
                    Platform.runLater(() -> tbl.getItems().setAll(rows));
                });

        content.getChildren().add(tbl);
        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }

    // Modal: Installment Reminders & Notices (Requirement 5)
    @FXML
    public void handleOpenReminders() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("تذكيرات الأقساط الشهرية");
        dialog.setHeaderText("قائمة الأقساط المستحقة والمتأخرة والرسائل الجاهزة للعملاء");

        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        ThemeManager.styleDialog(dialog);

        VBox content = new VBox(12);
        content.setPadding(new Insets(16));
        content.setPrefWidth(780);

        TableView<Map<String, Object>> tbl = new TableView<>();
        tbl.setPrefHeight(340);

        TableColumn<Map<String, Object>, String> colCustomer = new TableColumn<>("العميل");
        colCustomer.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().get("customerName") + "\n" + c.getValue().get("customerPhone")
        ));
        colCustomer.setPrefWidth(160);

        TableColumn<Map<String, Object>, String> colContract = new TableColumn<>("العقد");
        colContract.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().get("contractNumber"))));
        colContract.setPrefWidth(110);

        TableColumn<Map<String, Object>, String> colDate = new TableColumn<>("تاريخ الاستحقاق");
        colDate.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().get("dueDate"))));
        colDate.setPrefWidth(110);

        TableColumn<Map<String, Object>, String> colAmount = new TableColumn<>("المبلغ (دج)");
        colAmount.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().get("amountDue") + " د.ج"));
        colAmount.setPrefWidth(100);

        TableColumn<Map<String, Object>, String> colStatus = new TableColumn<>("الحالة");
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().get("status"))));
        colStatus.setPrefWidth(110);

        TableColumn<Map<String, Object>, HBox> colActions = new TableColumn<>("الإجراء والتذكير");
        colActions.setPrefWidth(180);
        colActions.setCellValueFactory(c -> {
            Map<String, Object> row = c.getValue();
            String msg = String.valueOf(row.get("reminderMessage"));

            Button btnCopy = new Button("📋 نسخ الرسالة");
            btnCopy.setStyle("-fx-background-color: #0284C7; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 4 8; -fx-background-radius: 6; -fx-cursor: hand;");
            btnCopy.setOnAction(e -> {
                ClipboardContent cc = new ClipboardContent();
                cc.putString(msg);
                Clipboard.getSystemClipboard().setContent(cc);
                showAlert("تم النسخ", "✅ تم نسخ نص التذكير العربي إلى الحافظة للإرسال.");
            });

            Button btnPrintNotice = new Button("🖨 إشعار");
            btnPrintNotice.setStyle("-fx-background-color: white; -fx-border-color: #CBD5E1; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 4 8; -fx-cursor: hand;");
            btnPrintNotice.setOnAction(e -> {
                String cName = String.valueOf(row.get("customerName"));
                String cPhone = String.valueOf(row.get("customerPhone"));
                String cNo = String.valueOf(row.get("contractNumber"));
                int instNo = Integer.parseInt(row.get("installmentNumber").toString());
                LocalDate dDate = LocalDate.parse(row.get("dueDate").toString());
                BigDecimal amt = new BigDecimal(row.get("amountDue").toString());
                CreditDocumentPrintHelper.showReminderNotice(cName, cPhone, cNo, instNo, dDate, amt, "0012345678", "99", "00799999001234567899");
            });

            HBox b = new HBox(6, btnCopy, btnPrintNotice);
            b.setAlignment(Pos.CENTER);
            return new SimpleObjectProperty<>(b);
        });

        tbl.getColumns().addAll(colCustomer, colContract, colDate, colAmount, colStatus, colActions);

        // Fetch reminders
        ApiClient.getInstance().getAsync("/api/v1/credit-contracts/reminders")
                .thenAccept(res -> {
                    List<Map<String, Object>> rows = new ArrayList<>();
                    if (res != null && res.isArray()) {
                        for (JsonNode n : res) {
                            Map<String, Object> m = new HashMap<>();
                            m.put("customerName", n.path("customerName").asText());
                            m.put("customerPhone", n.path("customerPhone").asText());
                            m.put("contractNumber", n.path("contractNumber").asText());
                            m.put("installmentNumber", n.path("installmentNumber").asInt(1));
                            m.put("dueDate", n.path("dueDate").asText());
                            m.put("amountDue", n.path("amountDue").asText());
                            m.put("status", n.path("status").asText());
                            m.put("reminderMessage", n.path("reminderMessage").asText(""));
                            rows.add(m);
                        }
                    }
                    Platform.runLater(() -> tbl.getItems().setAll(rows));
                });

        content.getChildren().add(tbl);
        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }

    // Modal: Customer Statement (Requirement 8)
    @FXML
    public void handleOpenCustomerStatement() {
        CreditContractItem selected = tableContracts.getSelectionModel().getSelectedItem();
        UUID customerId = selected != null ? selected.getCustomerId() : null;
        String customerName = selected != null ? selected.getCustomerName() : "العميل";
        String customerPhone = selected != null ? selected.getCustomerPhone() : "";

        if (customerId == null) {
            showAlert("تنبيه", "يرجى تحديد عقد من الجدول لعرض كشف حساب العميل التابع له.");
            return;
        }

        ApiClient.getInstance().getAsync("/api/v1/customers/" + customerId + "/transactions")
                .thenAccept(res -> {
                    List<Map<String, Object>> txs = new ArrayList<>();
                    if (res != null && res.has("content")) {
                        for (JsonNode n : res.get("content")) {
                            Map<String, Object> m = new HashMap<>();
                            m.put("createdAt", n.path("createdAt").asText());
                            m.put("type", n.path("type").asText());
                            m.put("description", n.path("description").asText());
                            m.put("amount", n.path("amount").asText());
                            m.put("balanceAfter", n.path("balanceAfter").asText());
                            txs.add(m);
                        }
                    }
                    Platform.runLater(() -> {
                        BigDecimal bal = selected.getRemainingBalance();
                        BigDecimal lim = new BigDecimal("100000");
                        CreditDocumentPrintHelper.showCustomerStatement(customerName, customerPhone, lim, bal, txs);
                    });
                }).exceptionally(ex -> {
                    Platform.runLater(() -> showAlert("خطأ", "فشل تحميل كشف الحساب: " + ex.getMessage()));
                    return null;
                });
    }

    private String getStatusText(String s) {
        return switch (s) {
            case "ACTIVE" -> "نشط";
            case "PARTIALLY_PAID" -> "مسدد جزئياً";
            case "OVERDUE" -> "متأخر ⚠️";
            case "COMPLETED" -> "مكتمل";
            case "SETTLED_EARLY" -> "تسوية مبكرة";
            case "CANCELLED" -> "ملغى";
            default -> s;
        };
    }

    private void showAlert(String title, String content) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(content);
        ThemeManager.styleDialog(a);
        a.showAndWait();
    }

    private void setupPaymentMethodCombo(ComboBox<String> cbMethod) {
        cbMethod.setConverter(new StringConverter<>() {
            @Override
            public String toString(String object) {
                if (object == null) return "";
                return switch (object) {
                    case "CARD" -> "بطاقة بنكية (CIB / الذهبية)";
                    case "CCP_TRANSFER" -> "تحويل بريد الجزائر (CCP)";
                    case "BANK_TRANSFER" -> "تحويل بنكي (Virement)";
                    default -> "نقداً (كاش)";
                };
            }
            @Override
            public String fromString(String string) { return string; }
        });
    }

    private void setupPricingRuleCombo(ComboBox<String> cbPricingRule) {
        cbPricingRule.setConverter(new StringConverter<>() {
            @Override
            public String toString(String object) {
                if (object == null) return "";
                if (I18n.isRtl()) {
                    return switch (object) {
                        case "FIXED_INCREASE" -> "مبلغ ثابت (دج)";
                        case "NO_INCREASE" -> "بدون زيادة (0%)";
                        default -> "نسبة مئوية (%)";
                    };
                } else {
                    return switch (object) {
                        case "FIXED_INCREASE" -> "Montant fixe (DZD)";
                        case "NO_INCREASE" -> "Sans augmentation (0%)";
                        default -> "Pourcentage (%)";
                    };
                }
            }
            @Override
            public String fromString(String string) { return string; }
        });
    }
}
