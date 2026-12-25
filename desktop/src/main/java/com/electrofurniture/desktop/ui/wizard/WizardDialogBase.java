package com.electrofurniture.desktop.ui.wizard;

import com.electrofurniture.desktop.core.i18n.I18n;
import com.electrofurniture.desktop.core.i18n.RtlUtil;
import com.electrofurniture.desktop.core.theme.ThemeManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * Base for all multi-step dialogs in ElectroMeublePro.
 * Provides: header, step pills, content stack, navigation footer.
 * Subclasses provide step panes and validation.
 */
public abstract class WizardDialogBase {

    protected final Stage stage = new Stage();
    protected int currentStep = 1;
    protected final int totalSteps;
    protected final String[] stepTitles;

    protected final StackPane contentStack = new StackPane();
    protected final VBox[] stepPanes;
    protected final HBox stepPills = new HBox(8);

    protected final Button btnBack = new Button("→  السابق");
    protected final Button btnNext = new Button("التالي  ←");
    protected final Button btnCancel = new Button("إلغاء");

    protected WizardDialogBase(Stage owner, String title, int totalSteps, String[] stepTitles) {
        this.totalSteps = totalSteps;
        this.stepTitles = stepTitles;
        this.stepPanes = new VBox[totalSteps];
        stage.initModality(Modality.WINDOW_MODAL);
        if (owner != null) stage.initOwner(owner);
        stage.setTitle(title);
    }

    /** Subclasses must implement: build each step pane */
    protected abstract VBox[] createStepPanes();

    /** Return false to block navigation forward */
    protected boolean validateCurrentStep() { return true; }

    /** Called when user clicks finish on the last step */
    protected abstract void onFinish();

    protected void buildUI() {
        VBox root = new VBox(14);
        root.setPadding(new Insets(18, 22, 18, 22));
        root.setStyle("-fx-background-color: #F4F7FC;");

        // Header
        VBox header = new VBox(2);
        header.setAlignment(Pos.CENTER_RIGHT);
        Label title = new Label(stage.getTitle());
        title.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        header.getChildren().add(title);

        // Step pills
        stepPills.setAlignment(Pos.CENTER);
        stepPills.setStyle("-fx-padding: 4 0;");
        for (int i = 0; i < totalSteps; i++) {
            Label pill = new Label((i + 1) + ". " + stepTitles[i]);
            pill.setId("wiz-pill-" + (i + 1));
            stepPills.getChildren().add(pill);
        }

        // Steps
        VBox[] built = createStepPanes();
        for (int i = 0; i < totalSteps; i++) {
            stepPanes[i] = built[i];
            contentStack.getChildren().add(built[i]);
        }

        // Footer
        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER_RIGHT);
        btnBack.getStyleClass().add("action-btn-view");
        btnBack.setPrefWidth(110);
        btnBack.setOnAction(e -> prevStep());
        btnNext.getStyleClass().add("btn-primary-solid");
        btnNext.setPrefWidth(180);
        btnNext.setOnAction(e -> nextStep());
        btnCancel.getStyleClass().add("action-btn-more");
        btnCancel.setOnAction(e -> stage.close());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        footer.getChildren().addAll(btnCancel, spacer, btnBack, btnNext);

        root.getChildren().addAll(header, stepPills, contentStack, footer);
        Scene scene = new Scene(root, 820, 640);
        ThemeManager.registerScene(scene);
        RtlUtil.applyRtl(root);
        stage.setScene(scene);
        updateStepUI();
    }

    protected void nextStep() {
        if (!validateCurrentStep()) return;
        if (currentStep < totalSteps) {
            currentStep++;
            updateStepUI();
        } else {
            onFinish();
        }
    }

    protected void prevStep() {
        if (currentStep > 1) {
            currentStep--;
            updateStepUI();
        }
    }

    protected void updateStepUI() {
        for (int i = 0; i < totalSteps; i++) {
            stepPanes[i].setVisible(i == (currentStep - 1));
            stepPanes[i].setManaged(i == (currentStep - 1));

            Label pill = (Label) stepPills.getChildren().get(i);
            if (i == (currentStep - 1)) {
                pill.setStyle("-fx-background-color: #1E6BFF; -fx-text-fill: white; -fx-padding: 6 12; -fx-background-radius: 14; -fx-font-weight: bold; -fx-font-size: 11px;");
            } else if (i < (currentStep - 1)) {
                pill.setStyle("-fx-background-color: #DCFCE7; -fx-text-fill: #16A34A; -fx-padding: 6 12; -fx-background-radius: 14; -fx-font-weight: bold; -fx-font-size: 11px;");
            } else {
                pill.setStyle("-fx-background-color: #E2E8F0; -fx-text-fill: #64748B; -fx-padding: 6 12; -fx-background-radius: 14; -fx-font-size: 11px;");
            }
        }
        boolean rtl = I18n.isRtl();
        btnCancel.setText(rtl ? "إلغاء" : "Annuler");
        btnBack.setDisable(currentStep == 1);
        btnBack.setText(rtl ? "→  السابق" : "←  Précédent");
        if (currentStep == totalSteps) {
            btnNext.setText(rtl ? "✓  حفظ" : "✓  Enregistrer");
        } else {
            btnNext.setText(rtl ? "التالي  ←" : "Suivant  →");
        }
    }

    public void show() {
        stage.showAndWait();
    }

    public Stage getStage() { return stage; }
}