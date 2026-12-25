package com.electrofurniture.desktop.ui.wizard;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

/** Shared styling helpers for all wizard dialogs. */
public final class WizardStyles {

    private WizardStyles() {}

    public static VBox createStepCard(String title) {
        VBox v = new VBox(14);
        v.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #E8EEF5; -fx-border-radius: 12; -fx-background-radius: 12; -fx-padding: 20;");
        Label l = new Label(title);
        l.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        v.getChildren().add(l);
        return v;
    }

    public static void addFormField(GridPane grid, int row, int col, String labelText, Node input) {
        VBox box = new VBox(4);
        box.setAlignment(Pos.CENTER_RIGHT);
        Label l = new Label(labelText);
        l.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #475569;");
        box.getChildren().addAll(l, input);
        grid.add(box, col, row);
    }

    public static GridPane createFormGrid() {
        GridPane g = new GridPane();
        g.setHgap(16);
        g.setVgap(12);
        g.setAlignment(Pos.CENTER_RIGHT);
        return g;
    }
}