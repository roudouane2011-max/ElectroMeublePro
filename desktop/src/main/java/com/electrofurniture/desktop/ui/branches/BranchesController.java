package com.electrofurniture.desktop.ui.branches;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.electrofurniture.desktop.core.i18n.RtlUtil;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import com.electrofurniture.desktop.model.BranchItem;
import com.electrofurniture.desktop.ui.branches.wizard.BranchWizardDialog;
import javafx.stage.Stage;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BranchesController {

    private static final Logger log = LoggerFactory.getLogger(BranchesController.class);

    @FXML private Label lblOrgName;
    @FXML private Label lblBranchCount;
    @FXML private TableView<BranchItem> tableBranches;
    @FXML private TableColumn<BranchItem, String> colMain;
    @FXML private TableColumn<BranchItem, String> colCode;
    @FXML private TableColumn<BranchItem, String> colName;
    @FXML private TableColumn<BranchItem, String> colPhone;
    @FXML private TableColumn<BranchItem, String> colAddress;
    @FXML private TableColumn<BranchItem, String> colUsers;
    @FXML private TableColumn<BranchItem, HBox> colActions;

    private final ObservableList<BranchItem> list = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        setupColumns();
        tableBranches.setItems(list);
        loadData();
    }

    private void setupColumns() {
        colMain.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().isMainBranch() ? "⭐ رئيسي" : ""));
        colCode.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getBranchCode() != null ? c.getValue().getBranchCode() : "—"));
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        colPhone.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getPhone() != null ? c.getValue().getPhone() : "—"));
        colAddress.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getAddress() != null ? c.getValue().getAddress() : "—"));
        colUsers.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUserCount() + " مستخدم"));

        colActions.setCellValueFactory(c -> {
            BranchItem b = c.getValue();
            HBox box = new HBox(6);
            box.setAlignment(Pos.CENTER);

            Button btnSwitch = new Button("🔀 تبديل");
            btnSwitch.setStyle("-fx-background-color: #EFF6FF; -fx-text-fill: #1E6BFF; -fx-font-weight: bold; -fx-padding: 4 10; -fx-background-radius: 6; -fx-cursor: hand;");
            btnSwitch.setOnAction(e -> switchTo(b));

            box.getChildren().add(btnSwitch);
            return new SimpleObjectProperty<>(box);
        });
    }

    @FXML
    public void loadData() {
        ApiClient.getInstance().getAsync("/api/v1/organization")
                .thenAccept(node -> Platform.runLater(() -> {
                    list.clear();
                    if (node == null) return;

                    String orgName = node.path("name").asText("—");
                    if (lblOrgName != null) lblOrgName.setText("🏢 " + orgName);

                    JsonNode branches = node.path("branches");
                    if (branches.isArray()) {
                        for (JsonNode b : branches) {
                            try {
                                BranchItem item = ApiClient.getInstance().getObjectMapper().treeToValue(b, BranchItem.class);
                                if (item != null) list.add(item);
                            } catch (Exception e) {
                                log.warn("Parse branch failed: {}", e.getMessage());
                            }
                        }
                    }
                    if (lblBranchCount != null)
                        lblBranchCount.setText(list.size() + " فرع");
                }))
                .exceptionally(ex -> {
                    log.error("Load branches failed: {}", ex.getMessage());
                    return null;
                });
    }

    @FXML
    public void handleAddBranch() {
        Stage owner = tableBranches != null && tableBranches.getScene() != null
                ? (Stage) tableBranches.getScene().getWindow()
                : null;
        BranchWizardDialog wizard = new BranchWizardDialog(owner, (v) -> loadData());
        wizard.show();
    }

    private void switchTo(BranchItem b) {
        Alert c = new Alert(Alert.AlertType.CONFIRMATION);
        c.setTitle("تبديل الفرع");
        c.setHeaderText("هل تريد التبديل إلى: " + b.getName() + "؟");
        c.setContentText("سيتم إعادة توجيه كل الصفحات إلى الفرع الجديد.");
        ThemeManager.styleDialog(c);

        c.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                ApiClient.getInstance().postAsync("/api/v1/organization/switch-store",
                                Map.of("storeId", b.getId()), JsonNode.class)
                        .thenCompose(res -> ApiClient.getInstance()
                                .postAsync("/api/v1/auth/refresh-branch", new HashMap<>(), JsonNode.class))
                        .thenAccept(refreshRes -> Platform.runLater(() -> {
                            try {
                                String newAccess = refreshRes.path("accessToken").asText(null);
                                String newRefresh = refreshRes.path("refreshToken").asText(null);
                                if (newAccess != null) {
                                    com.electrofurniture.desktop.core.auth.UserSession.getInstance()
                                            .updateTokens(newAccess, newRefresh);
                                }
                                Alert a = new Alert(Alert.AlertType.INFORMATION,
                                        "✅ تم التبديل إلى " + b.getName() + "\n\n" +
                                        "الفرع الجديد نشط الآن. سيتم تحديث جميع الصفحات.",
                                        ButtonType.OK);
                                ThemeManager.styleDialog(a);
                                a.showAndWait();
                            } catch (Exception e) {
                                log.error("Token refresh failed: {}", e.getMessage());
                            }
                        }))
                        .exceptionally(ex -> {
                            Platform.runLater(() -> {
                                Alert a = new Alert(Alert.AlertType.ERROR,
                                        "فشل التبديل: " + ex.getMessage(), ButtonType.OK);
                                ThemeManager.styleDialog(a);
                                a.showAndWait();
                            });
                            return null;
                        });
            }
        });
    }
}