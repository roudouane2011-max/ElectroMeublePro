package com.electrofurniture.desktop.ui.users;

import com.electrofurniture.desktop.core.api.ApiClient;
import com.electrofurniture.desktop.core.auth.UserSession;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import com.electrofurniture.desktop.model.UserItem;
import com.electrofurniture.desktop.ui.users.wizard.UserWizardDialog;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public class UsersController {

    private static final Logger log = LoggerFactory.getLogger(UsersController.class);

    @FXML private TableView<UserItem> tableUsers;
    @FXML private TableColumn<UserItem, String> colFullName;
    @FXML private TableColumn<UserItem, String> colUsername;
    @FXML private TableColumn<UserItem, String> colPhone;
    @FXML private TableColumn<UserItem, String> colRoles;
    @FXML private TableColumn<UserItem, Label> colActive;
    @FXML private TableColumn<UserItem, HBox> colActions;

    private final ObservableList<UserItem> list = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        setupColumns();
        tableUsers.setItems(list);
        loadData();
    }

    private void setupColumns() {
        colFullName.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getFullName() != null ? c.getValue().getFullName() : "—"));
        colUsername.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getUsername() != null ? c.getValue().getUsername() : "—"));
        colPhone.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getPhone() != null ? c.getValue().getPhone() : "—"));
        colRoles.setCellValueFactory(c -> {
            List<String> roles = c.getValue().getRoles();
            return new SimpleStringProperty(roles != null ? String.join(" • ", roles) : "—");
        });

        colActive.setCellValueFactory(c -> {
            boolean active = c.getValue().isActive();
            Label lbl = new Label(active ? "✅ نشط" : "⛔ موقوف");
            lbl.setStyle(active
                    ? "-fx-text-fill: #10B981; -fx-font-weight: bold; -fx-font-size: 12px; -fx-background-color: #ECFDF5; -fx-padding: 3 8; -fx-background-radius: 4;"
                    : "-fx-text-fill: #DC2626; -fx-font-weight: bold; -fx-font-size: 12px; -fx-background-color: #FEF2F2; -fx-padding: 3 8; -fx-background-radius: 4;");
            return new SimpleObjectProperty<>(lbl);
        });

        colActions.setCellValueFactory(c -> {
            UserItem u = c.getValue();
            HBox box = new HBox(6);
            box.setAlignment(Pos.CENTER);

            // 1. Details button
            Button btnDetails = new Button("📊 التفاصيل");
            btnDetails.setStyle("-fx-background-color: #EFF6FF; -fx-text-fill: #1E40AF; -fx-padding: 4 9; -fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 11.5px; -fx-font-weight: bold;");
            btnDetails.setOnAction(e -> handleShowDetails(u));

            // 2. Toggle Status button (Activate / Deactivate)
            Button btnToggle;
            if (u.isActive()) {
                btnToggle = new Button("⛔ إيقاف");
                btnToggle.setStyle("-fx-background-color: #FEF3C7; -fx-text-fill: #B45309; -fx-padding: 4 9; -fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 11.5px; -fx-font-weight: bold;");
            } else {
                btnToggle = new Button("✅ تفعيل");
                btnToggle.setStyle("-fx-background-color: #ECFDF5; -fx-text-fill: #047857; -fx-padding: 4 9; -fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 11.5px; -fx-font-weight: bold;");
            }
            btnToggle.setOnAction(e -> handleToggleStatus(u));

            // 3. Reset Password button
            Button btnReset = new Button("🔑 كلمة سر");
            btnReset.setStyle("-fx-background-color: #F1F5F9; -fx-text-fill: #475569; -fx-padding: 4 9; -fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 11.5px;");
            btnReset.setOnAction(e -> resetPassword(u));

            // 4. Delete button
            Button btnDelete = new Button("🗑 حذف");
            btnDelete.setStyle("-fx-background-color: #FEE2E2; -fx-text-fill: #DC2626; -fx-padding: 4 9; -fx-background-radius: 6; -fx-cursor: hand; -fx-font-size: 11.5px; -fx-font-weight: bold;");
            btnDelete.setOnAction(e -> handleDeleteUser(u));

            box.getChildren().addAll(btnDetails, btnToggle, btnReset, btnDelete);
            return new SimpleObjectProperty<>(box);
        });
    }

    @FXML
    public void loadData() {
        ApiClient.getInstance().getAsync("/api/v1/users?size=200")
                .thenAccept(node -> Platform.runLater(() -> {
                    list.clear();
                    if (node == null || !node.has("content")) return;
                    for (JsonNode u : node.get("content")) {
                        try {
                            UserItem item = ApiClient.getInstance().getObjectMapper().treeToValue(u, UserItem.class);
                            if (item != null) list.add(item);
                        } catch (Exception e) {
                            log.warn("Parse user failed: {}", e.getMessage());
                        }
                    }
                }))
                .exceptionally(ex -> {
                    log.error("Load users failed: {}", ex.getMessage());
                    return null;
                });
    }

    @FXML
    public void handleAddUser() {
        Stage owner = getStage();
        UserWizardDialog wizard = new UserWizardDialog(owner, (v) -> loadData());
        wizard.show();
    }

    private void handleShowDetails(UserItem user) {
        if (user == null) return;
        Stage owner = getStage();
        UserDetailsDialog dialog = new UserDetailsDialog(owner, user);
        dialog.showAndWait();
    }

    private void handleToggleStatus(UserItem user) {
        if (user == null) return;

        // Prevent self-deactivation
        if (user.getId() != null && user.getId().equals(UserSession.getInstance().getUserId())) {
            Alert a = new Alert(Alert.AlertType.WARNING, "لا يمكنك إيقاف حسابك الحالي المسجل به الدخول!", ButtonType.OK);
            ThemeManager.styleDialog(a);
            a.showAndWait();
            return;
        }

        String actionName = user.isActive() ? "إيقاف حساب" : "تفعيل حساب";
        String confirmMsg = user.isActive()
                ? "هل أنت متأكد من إيقاف المستخدم: " + user.getFullName() + "؟\nلن يتمكن من تسجيل الدخول حتى يُعاد تفعيله."
                : "هل أنت متأكد من إعادة تفعيل المستخدم: " + user.getFullName() + "؟";

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, confirmMsg, ButtonType.YES, ButtonType.NO);
        confirm.setTitle(actionName);
        confirm.setHeaderText(null);
        ThemeManager.styleDialog(confirm);

        Optional<ButtonType> res = confirm.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.YES) {
            ApiClient.getInstance().patchAsync("/api/v1/users/" + user.getId() + "/toggle-status", null, JsonNode.class)
                    .thenAccept(resp -> Platform.runLater(() -> {
                        loadData();
                        Alert success = new Alert(Alert.AlertType.INFORMATION,
                                user.isActive() ? "تم إيقاف حساب المستخدم بنجاح." : "تم تفعيل حساب المستخدم بنجاح.",
                                ButtonType.OK);
                        ThemeManager.styleDialog(success);
                        success.showAndWait();
                    }))
                    .exceptionally(ex -> {
                        log.error("Toggle user status failed: {}", ex.getMessage());
                        Platform.runLater(() -> {
                            Alert err = new Alert(Alert.AlertType.ERROR, "فشل تغيير حالة المستخدم: " + ex.getMessage(), ButtonType.OK);
                            ThemeManager.styleDialog(err);
                            err.showAndWait();
                        });
                        return null;
                    });
        }
    }

    private void handleDeleteUser(UserItem user) {
        if (user == null) return;

        // Prevent self-deletion
        if (user.getId() != null && user.getId().equals(UserSession.getInstance().getUserId())) {
            Alert a = new Alert(Alert.AlertType.WARNING, "لا يمكنك حذف حسابك الحالي المسجل به الدخول!", ButtonType.OK);
            ThemeManager.styleDialog(a);
            a.showAndWait();
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "هل أنت متأكد من حذف المستخدم: " + user.getFullName() + " (" + user.getUsername() + ")؟\nسيتم تعطيل الحساب ولن يتمكن من الدخول نهائياً.",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("تأكيد حذف المستخدم");
        confirm.setHeaderText(null);
        ThemeManager.styleDialog(confirm);

        Optional<ButtonType> res = confirm.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.YES) {
            ApiClient.getInstance().deleteAsync("/api/v1/users/" + user.getId())
                    .thenAccept(v -> Platform.runLater(() -> {
                        loadData();
                        Alert success = new Alert(Alert.AlertType.INFORMATION, "✅ تم حذف المستخدم بنجاح.", ButtonType.OK);
                        ThemeManager.styleDialog(success);
                        success.showAndWait();
                    }))
                    .exceptionally(ex -> {
                        log.error("Delete user failed: {}", ex.getMessage());
                        Platform.runLater(() -> {
                            Alert err = new Alert(Alert.AlertType.ERROR, "فشل حذف المستخدم: " + ex.getMessage(), ButtonType.OK);
                            ThemeManager.styleDialog(err);
                            err.showAndWait();
                        });
                        return null;
                    });
        }
    }

    private void resetPassword(UserItem u) {
        TextInputDialog d = new TextInputDialog();
        d.setTitle("إعادة تعيين كلمة المرور");
        d.setHeaderText("المستخدم: " + u.getFullName() + " (" + u.getUsername() + ")");
        d.setContentText("كلمة المرور الجديدة (8 أحرف على الأقل):");
        ThemeManager.styleDialog(d);

        d.showAndWait().ifPresent(pwd -> {
            if (pwd.length() < 8) {
                Alert a = new Alert(Alert.AlertType.WARNING, "كلمة المرور قصيرة جدًا", ButtonType.OK);
                ThemeManager.styleDialog(a);
                a.showAndWait();
                return;
            }
            ApiClient.getInstance().postAsync("/api/v1/users/" + u.getId() + "/reset-password",
                            Map.of("newPassword", pwd), Void.class)
                    .thenAccept(v -> Platform.runLater(() -> {
                        Alert a = new Alert(Alert.AlertType.INFORMATION, "✅ تم تحديث كلمة المرور", ButtonType.OK);
                        ThemeManager.styleDialog(a);
                        a.showAndWait();
                    }))
                    .exceptionally(ex -> {
                        Platform.runLater(() -> {
                            Alert a = new Alert(Alert.AlertType.ERROR, "فشل: " + ex.getMessage(), ButtonType.OK);
                            ThemeManager.styleDialog(a);
                            a.showAndWait();
                        });
                        return null;
                    });
        });
    }

    private Stage getStage() {
        return tableUsers != null && tableUsers.getScene() != null
                ? (Stage) tableUsers.getScene().getWindow()
                : null;
    }
}
