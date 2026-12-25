package com.electrofurniture.desktop.core.i18n;

import javafx.geometry.NodeOrientation;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Centralized RTL helper.
 * Applied automatically by MainLayoutController after each FXML load.
 */
public final class RtlUtil {

    private RtlUtil() {}

    public static void applyRtl(Node root) {
        if (root == null) return;
        boolean rtl = I18n.isRtl();
        applyToNode(root, rtl);
    }

    private static void applyToNode(Node node, boolean rtl) {
        if (node == null) return;

        // 1) NodeOrientation — only set if not bound (avoid "A bound value cannot be set")
        if (node instanceof Parent parent) {
            if (!parent.nodeOrientationProperty().isBound()) {
                NodeOrientation desired = rtl
                        ? NodeOrientation.RIGHT_TO_LEFT
                        : NodeOrientation.LEFT_TO_RIGHT;
                if (parent.getNodeOrientation() != desired) {
                    parent.setNodeOrientation(desired);
                }
            }
        }

        // 2) HBox: JavaFX does NOT flip child order in RTL → do it manually
        if (node instanceof HBox hbox) {
            reverseHBoxChildren(hbox, rtl);
        }

        // 3) SplitPane: flip divider positions
        if (node instanceof SplitPane sp) {
            flipSplitPane(sp, rtl);
        }

        // 4) TableView: reverse column order
        if (node instanceof TableView<?> tv) {
            reverseTableColumns(tv, rtl);
        }

        // 5) Recurse
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                applyToNode(child, rtl);
            }
        }
    }

    // ══════════════════════════════════════════════════════════
    private static void reverseHBoxChildren(HBox hbox, boolean rtl) {
        if (hbox.getChildren().isEmpty()) return;

        Object marker = hbox.getProperties().get("rtl-hbox");
        Boolean applied = (marker instanceof Boolean) ? (Boolean) marker : null;

        if (rtl && !Boolean.TRUE.equals(applied)) {
            List<Node> children = new ArrayList<>(hbox.getChildren());
            Collections.reverse(children);
            hbox.getChildren().setAll(children);
            hbox.getProperties().put("rtl-hbox", Boolean.TRUE);
        } else if (!rtl && Boolean.TRUE.equals(applied)) {
            List<Node> children = new ArrayList<>(hbox.getChildren());
            Collections.reverse(children);
            hbox.getChildren().setAll(children);
            hbox.getProperties().put("rtl-hbox", Boolean.FALSE);
        }
    }

    private static void flipSplitPane(SplitPane sp, boolean rtl) {
        Object marker = sp.getProperties().get("rtl-split");
        Boolean applied = (marker instanceof Boolean) ? (Boolean) marker : null;

        boolean needFlip = (rtl && !Boolean.TRUE.equals(applied))
                        || (!rtl && Boolean.TRUE.equals(applied));

        if (needFlip) {
            double[] positions = sp.getDividerPositions();
            if (positions.length > 0) {
                double[] flipped = new double[positions.length];
                for (int i = 0; i < positions.length; i++) {
                    flipped[i] = 1.0 - positions[i];
                }
                sp.setDividerPositions(flipped);
            }
            sp.getProperties().put("rtl-split", rtl);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void reverseTableColumns(TableView<?> tv, boolean rtl) {
        if (tv.getColumns().isEmpty()) return;

        Object marker = tv.getProperties().get("rtl-table");
        Boolean applied = (marker instanceof Boolean) ? (Boolean) marker : null;

        if (rtl && !Boolean.TRUE.equals(applied)) {
            List cols = new ArrayList(tv.getColumns());
            Collections.reverse(cols);
            ((TableView) tv).getColumns().setAll(cols);
            tv.getProperties().put("rtl-table", Boolean.TRUE);
        } else if (!rtl && Boolean.TRUE.equals(applied)) {
            List cols = new ArrayList(tv.getColumns());
            Collections.reverse(cols);
            ((TableView) tv).getColumns().setAll(cols);
            tv.getProperties().put("rtl-table", Boolean.FALSE);
        }
    }
}