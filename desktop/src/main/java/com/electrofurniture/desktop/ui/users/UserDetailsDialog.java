package com.electrofurniture.desktop.ui.users;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.electrofurniture.desktop.core.i18n.RtlUtil;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import com.electrofurniture.desktop.model.UserActivitySummary;
import com.electrofurniture.desktop.model.UserActivitySummary.RecentActivityItem;
import com.electrofurniture.desktop.model.UserItem;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public class UserDetailsDialog extends Dialog<Void> {

    private static final Logger log = LoggerFactory.getLogger(UserDetailsDialog.class);
    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private final UUID userId;
    private final String initialDisplayName;

    // UI elements to update dynamically
    private final VBox rootBox = new VBox(16);
    private final StackPane contentStack = new StackPane();
    private final VBox detailsBox = new VBox(16);
    private final VBox loadingBox = new VBox(12);
    private final VBox errorBox = new VBox(12);

    private final Label lblFullName = new Label();
    private final Label lblUsername = new Label();
    private final Label lblPhone = new Label();
    private final Label lblStatusBadge = new Label();
    private final Label lblRoles = new Label();
    private final Label lblCreatedAt = new Label();
    private final Label lblLastLogin = new Label();

    // KPI labels
    private final Label lblSalesCount = new Label("0");
    private final Label lblSalesAmount = new Label("0.00 دج");
    private final Label lblStockTotal = new Label("0");
    private final Label lblStockEntries = new Label("0");
    private final Label lblStockExits = new Label("0");
    private final Label lblCreditCount = new Label("0");
    private final Label lblCreditAmount = new Label("0.00 دج");

    // Activity table
    private final TableView<RecentActivityItem> tableActivities = new TableView<>();
    private final ObservableList<RecentActivityItem> activitiesList = FXCollections.observableArrayList();

    public UserDetailsDialog(Stage owner, UserItem user) {
        this.userId = user.getId();
        this.initialDisplayName = user.getFullName() != null && !user.getFullName().isBlank()
                ? user.getFullName() : user.getUsername();

        initModality(Modality.APPLICATION_MODAL);
        if (owner != null) {
            initOwner(owner);
        }

        setTitle("📊 تفاصيل ونشاط المستخدم: " + initialDisplayName);
        setHeaderText(null);

        buildUI();
        ThemeManager.styleDialog(this);
        RtlUtil.applyRtl(getDialogPane());

        loadUserData();
    }

    private void buildUI() {
        DialogPane pane = getDialogPane();
        pane.setPrefSize(840, 680);
        pane.getButtonTypes().add(ButtonType.CLOSE);

        // Header style
        Button closeBtn = (Button) pane.lookupButton(ButtonType.CLOSE);
        if (closeBtn != null) {
            closeBtn.setText("إغلاق");
            closeBtn.setStyle("-fx-background-color: #1E6BFF; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 24; -fx-background-radius: 6; -fx-cursor: hand;");
        }

        rootBox.setPadding(new Insets(16));
        rootBox.setStyle("-fx-background-color: #F8FAFC;");

        // Top Profile Banner
        VBox profileBanner = createProfileBanner();

        // 3 KPI Cards
        HBox kpiRow = createKpiRow();

        // Recent Activity Section
        VBox activitySection = createActivitySection();

        detailsBox.getChildren().addAll(profileBanner, kpiRow, activitySection);
        detailsBox.setVisible(false);

        // Loading view
        loadingBox.setAlignment(Pos.CENTER);
        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setPrefSize(48, 48);
        Label lblLoading = new Label("جاري تحميل بيانات وإحصائيات المستخدم...");
        lblLoading.setStyle("-fx-text-fill: #475569; -fx-font-size: 14px; -fx-font-weight: bold;");
        loadingBox.getChildren().addAll(spinner, lblLoading);

        // Error view
        errorBox.setAlignment(Pos.CENTER);
        errorBox.setVisible(false);
        Label lblError = new Label("تعذر تحميل بيانات المستخدم من الخادم");
        lblError.setStyle("-fx-text-fill: #DC2626; -fx-font-size: 14px; -fx-font-weight: bold;");
        Button btnRetry = new Button("🔄 إعادة المحاولة");
        btnRetry.setStyle("-fx-background-color: #1E6BFF; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8 18; -fx-background-radius: 6;");
        btnRetry.setOnAction(e -> loadUserData());
        errorBox.getChildren().addAll(lblError, btnRetry);

        contentStack.getChildren().addAll(loadingBox, errorBox, detailsBox);
        VBox.setVgrow(contentStack, Priority.ALWAYS);

        rootBox.getChildren().add(contentStack);
        pane.setContent(rootBox);
    }

    private VBox createProfileBanner() {
        VBox card = new VBox(10);
        card.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #E2E8F0; -fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 14 18;");

        HBox topRow = new HBox(12);
        topRow.setAlignment(Pos.CENTER_LEFT);

        Label iconLbl = new Label("👤");
        iconLbl.setStyle("-fx-font-size: 26px; -fx-background-color: #EFF6FF; -fx-padding: 6 12; -fx-background-radius: 50;");

        VBox namesBox = new VBox(2);
        lblFullName.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
        lblUsername.setStyle("-fx-font-size: 13px; -fx-text-fill: #64748B;");
        namesBox.getChildren().addAll(lblFullName, lblUsername);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        lblStatusBadge.setStyle("-fx-padding: 4 12; -fx-background-radius: 16; -fx-font-size: 12px; -fx-font-weight: bold;");

        topRow.getChildren().addAll(iconLbl, namesBox, spacer, lblStatusBadge);

        // Meta info line
        HBox metaRow = new HBox(20);
        metaRow.setAlignment(Pos.CENTER_LEFT);
        metaRow.setStyle("-fx-padding: 4 0 0 0;");

        lblPhone.setStyle("-fx-font-size: 12px; -fx-text-fill: #334155;");
        lblRoles.setStyle("-fx-font-size: 12px; -fx-text-fill: #334155; -fx-font-weight: bold;");
        lblCreatedAt.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B;");
        lblLastLogin.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B;");

        metaRow.getChildren().addAll(lblRoles, lblPhone, lblCreatedAt, lblLastLogin);

        card.getChildren().addAll(topRow, metaRow);
        return card;
    }

    private HBox createKpiRow() {
        HBox row = new HBox(14);
        row.setAlignment(Pos.CENTER);

        // Sales Card
        VBox cardSales = createSingleKpiCard("🛍️ نشاط المبيعات", "#1E6BFF", "#EFF6FF",
                new Label("إجمالي المبيعات المؤكدة:"), lblSalesAmount,
                new Label("عدد الفواتير المنشأة:"), lblSalesCount);
        HBox.setHgrow(cardSales, Priority.ALWAYS);

        // Stock Card
        VBox cardStock = createSingleKpiCard("📦 حركات المخزون والمستودع", "#10B981", "#ECFDF5",
                new Label("إجمالي الحركات المسجلة:"), lblStockTotal,
                new Label("إدخال (توريد):"), lblStockEntries,
                new Label("إخراج (صرف):"), lblStockExits);
        HBox.setHgrow(cardStock, Priority.ALWAYS);

        // Credit Card
        VBox cardCredit = createSingleKpiCard("💳 عقود التقسيط والائتمان", "#8B5CF6", "#F5F3FF",
                new Label("إجمالي مبالغ التقسيط:"), lblCreditAmount,
                new Label("عدد العقود المنشأة:"), lblCreditCount);
        HBox.setHgrow(cardCredit, Priority.ALWAYS);

        row.getChildren().addAll(cardSales, cardStock, cardCredit);
        return row;
    }

    private VBox createSingleKpiCard(String title, String primaryColor, String bgColor, Node... contentNodes) {
        VBox box = new VBox(8);
        box.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #E2E8F0; -fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 12 14;");

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle("-fx-background-color: " + bgColor + "; -fx-padding: 6 10; -fx-background-radius: 6;");

        Label lblTitle = new Label(title);
        lblTitle.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: " + primaryColor + ";");
        header.getChildren().add(lblTitle);

        VBox content = new VBox(6);
        content.setPadding(new Insets(4, 2, 2, 2));

        for (int i = 0; i < contentNodes.length; i += 2) {
            if (i + 1 < contentNodes.length) {
                HBox line = new HBox(6);
                line.setAlignment(Pos.CENTER_LEFT);
                Node labelNode = contentNodes[i];
                Node valueNode = contentNodes[i + 1];

                if (labelNode instanceof Label l) {
                    l.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #64748B;");
                }
                if (valueNode instanceof Label v) {
                    v.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
                }

                Region sp = new Region();
                HBox.setHgrow(sp, Priority.ALWAYS);
                line.getChildren().addAll(labelNode, sp, valueNode);
                content.getChildren().add(line);
            }
        }

        box.getChildren().addAll(header, content);
        return box;
    }

    private VBox createActivitySection() {
        VBox sec = new VBox(8);
        VBox.setVgrow(sec, Priority.ALWAYS);

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("📋 سجل آخر الأنشطة والعمليات التي قام بها المستخدم (Audit Log)");
        title.setStyle("-fx-font-size: 13.5px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        header.getChildren().add(title);

        tableActivities.setItems(activitiesList);
        tableActivities.setPlaceholder(new Label("لم يتم تسجيل أي أنشطة لهذا المستخدم بعد"));
        VBox.setVgrow(tableActivities, Priority.ALWAYS);
        tableActivities.setPrefHeight(220);

        // Columns
        TableColumn<RecentActivityItem, String> colTime = new TableColumn<>("التاريخ والوقت");
        colTime.setPrefWidth(160);
        colTime.setCellValueFactory(c -> {
            Instant t = c.getValue().getTimestamp();
            return new SimpleStringProperty(t != null ? DATE_TIME_FORMATTER.format(t) : "—");
        });

        TableColumn<RecentActivityItem, Label> colAction = new TableColumn<>("نوع الإجراء");
        colAction.setPrefWidth(220);
        colAction.setCellValueFactory(c -> {
            RecentActivityItem item = c.getValue();
            String text = item.getActionArabic() != null && !item.getActionArabic().isBlank()
                    ? item.getActionArabic()
                    : item.getAction();
            Label lbl = new Label(text);
            lbl.setStyle("-fx-background-color: #EFF6FF; -fx-text-fill: #1E40AF; -fx-padding: 3 8; -fx-background-radius: 4; -fx-font-weight: bold; -fx-font-size: 11px;");
            return new javafx.beans.property.SimpleObjectProperty<>(lbl);
        });

        TableColumn<RecentActivityItem, String> colDetails = new TableColumn<>("التفاصيل");
        colDetails.setPrefWidth(380);
        colDetails.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDetails() != null ? c.getValue().getDetails() : "—"));

        tableActivities.getColumns().addAll(colTime, colAction, colDetails);

        sec.getChildren().addAll(header, tableActivities);
        return sec;
    }

    private void loadUserData() {
        loadingBox.setVisible(true);
        errorBox.setVisible(false);
        detailsBox.setVisible(false);

        ApiClient.getInstance().getAsync("/api/v1/users/" + userId + "/activity-summary", UserActivitySummary.class)
                .thenAccept(summary -> Platform.runLater(() -> populateData(summary)))
                .exceptionally(ex -> {
                    log.error("Failed to fetch user activity summary: {}", ex.getMessage());
                    Platform.runLater(() -> {
                        loadingBox.setVisible(false);
                        errorBox.setVisible(true);
                        detailsBox.setVisible(false);
                    });
                    return null;
                });
    }

    private void populateData(UserActivitySummary summary) {
        if (summary == null) {
            loadingBox.setVisible(false);
            errorBox.setVisible(true);
            return;
        }

        // Profile details
        lblFullName.setText(summary.getFullName() != null && !summary.getFullName().isBlank()
                ? summary.getFullName() : summary.getUsername());
        lblUsername.setText("اسم المستخدم: @" + summary.getUsername());
        lblPhone.setText("📞 " + (summary.getPhone() != null && !summary.getPhone().isBlank() ? summary.getPhone() : "غير محدد"));

        if (summary.isActive()) {
            lblStatusBadge.setText("✅ نشط ويعمل");
            lblStatusBadge.setStyle("-fx-background-color: #ECFDF5; -fx-text-fill: #047857; -fx-font-weight: bold; -fx-padding: 4 12; -fx-background-radius: 16;");
        } else {
            lblStatusBadge.setText("⛔ موقوف عن العمل");
            lblStatusBadge.setStyle("-fx-background-color: #FEF2F2; -fx-text-fill: #B91C1C; -fx-font-weight: bold; -fx-padding: 4 12; -fx-background-radius: 16;");
        }

        String rolesStr = summary.getRoles() != null && !summary.getRoles().isEmpty()
                ? String.join(" • ", summary.getRoles()) : "مستخدم عام";
        lblRoles.setText("🛡️ " + rolesStr);

        lblCreatedAt.setText("📅 تاريخ التسجيل: " + (summary.getCreatedAt() != null
                ? DATE_TIME_FORMATTER.format(summary.getCreatedAt()) : "—"));
        lblLastLogin.setText("🕒 آخر دخول: " + (summary.getLastLogin() != null
                ? DATE_TIME_FORMATTER.format(summary.getLastLogin()) : "لم يسجل بعد"));

        // KPI metrics
        lblSalesCount.setText(String.valueOf(summary.getTotalSalesCount()));
        lblSalesAmount.setText(summary.getTotalSalesAmount() != null
                ? String.format("%,.2f دج", summary.getTotalSalesAmount()) : "0.00 دج");

        lblStockTotal.setText(String.valueOf(summary.getTotalStockMovements()));
        lblStockEntries.setText(String.valueOf(summary.getStockEntriesCount()));
        lblStockExits.setText(String.valueOf(summary.getStockExitsCount()));

        lblCreditCount.setText(String.valueOf(summary.getTotalCreditContracts()));
        lblCreditAmount.setText(summary.getTotalCreditFinancedAmount() != null
                ? String.format("%,.2f دج", summary.getTotalCreditFinancedAmount()) : "0.00 دج");

        // Activities
        activitiesList.clear();
        if (summary.getRecentActivities() != null) {
            activitiesList.addAll(summary.getRecentActivities());
        }

        loadingBox.setVisible(false);
        errorBox.setVisible(false);
        detailsBox.setVisible(true);
    }
}
