package com.electrofurniture.desktop.core.theme;

import javafx.scene.Scene;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class ThemeManager {

    public enum Theme {
        DARK, LIGHT
    }

    private static Theme currentTheme = Theme.LIGHT;
    private static final List<Scene> trackedScenes = new ArrayList<>();

    static {
        loadCustomFonts();
    }

    private static void loadCustomFonts() {
        String[] fontFiles = {
            "/fonts/Tajawal-Regular.ttf",
            "/fonts/Tajawal-Medium.ttf",
            "/fonts/Tajawal-Bold.ttf",
            "/fonts/SegoeUI-Regular.ttf",
            "/fonts/SegoeUI-Bold.ttf",
            "/fonts/Alarabiya.ttf"
        };
        for (String f : fontFiles) {
            try {
                var stream = ThemeManager.class.getResourceAsStream(f);
                if (stream != null) {
                    javafx.scene.text.Font.loadFont(stream, 14);
                }
            } catch (Exception ignored) {}
        }
    }

    public static Theme getCurrentTheme() {
        return currentTheme;
    }

    public static void toggleTheme() {
        setTheme(currentTheme == Theme.DARK ? Theme.LIGHT : Theme.DARK);
    }

    public static void setTheme(Theme theme) {
        currentTheme = theme;
        for (Scene scene : trackedScenes) {
            applyTheme(scene);
        }
    }

    public static void registerScene(Scene scene) {
        if (!trackedScenes.contains(scene)) {
            trackedScenes.add(scene);
        }
        applyTheme(scene);
    }

    public static void unregisterScene(Scene scene) {
        trackedScenes.remove(scene);
    }

    public static void applyTheme(Scene scene) {
        if (scene == null) return;

        scene.getStylesheets().clear();

        URL appCss = ThemeManager.class.getResource("/css/app.css");
        if (appCss != null) {
            scene.getStylesheets().add(appCss.toExternalForm());
        }

        String themeCssFile = (currentTheme == Theme.DARK) ? "/css/dark.css" : "/css/light.css";
        URL themeCss = ThemeManager.class.getResource(themeCssFile);
        if (themeCss != null) {
            scene.getStylesheets().add(themeCss.toExternalForm());
        }
    }

    public static void styleDialog(javafx.scene.control.Dialog<?> dialog) {
        if (dialog == null) return;
        styleDialogPane(dialog.getDialogPane());
    }

    public static void styleDialogPane(javafx.scene.control.DialogPane pane) {
        if (pane == null) return;

        pane.getStylesheets().clear();
        URL appCss = ThemeManager.class.getResource("/css/app.css");
        if (appCss != null) {
            pane.getStylesheets().add(appCss.toExternalForm());
        }
        String themeCssFile = (currentTheme == Theme.DARK) ? "/css/dark.css" : "/css/light.css";
        URL themeCss = ThemeManager.class.getResource(themeCssFile);
        if (themeCss != null) {
            pane.getStylesheets().add(themeCss.toExternalForm());
        }

        com.electrofurniture.desktop.core.i18n.RtlUtil.applyRtl(pane);
        localizeDialogButtons(pane);

        if (pane.getScene() != null) {
            registerScene(pane.getScene());
        }
        pane.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                registerScene(newScene);
                localizeDialogButtons(pane);
            }
        });
    }

    private static void localizeDialogButtons(javafx.scene.control.DialogPane pane) {
        if (pane == null) return;
        applyButtonLocalization(pane);
        javafx.application.Platform.runLater(() -> applyButtonLocalization(pane));
    }

    private static void applyButtonLocalization(javafx.scene.control.DialogPane pane) {
        for (javafx.scene.control.ButtonType bt : pane.getButtonTypes()) {
            javafx.scene.Node node = pane.lookupButton(bt);
            if (node instanceof javafx.scene.control.Button btn) {
                if (bt == javafx.scene.control.ButtonType.OK) {
                    btn.setText("موافق");
                    if (!btn.getStyleClass().contains("btn-primary-solid")) {
                        btn.getStyleClass().add("btn-primary-solid");
                    }
                } else if (bt == javafx.scene.control.ButtonType.CANCEL) {
                    btn.setText("إلغاء");
                    if (!btn.getStyleClass().contains("action-btn-view")) {
                        btn.getStyleClass().add("action-btn-view");
                    }
                } else if (bt == javafx.scene.control.ButtonType.YES) {
                    btn.setText("نعم");
                    if (!btn.getStyleClass().contains("btn-primary-solid")) {
                        btn.getStyleClass().add("btn-primary-solid");
                    }
                } else if (bt == javafx.scene.control.ButtonType.NO) {
                    btn.setText("لا");
                    if (!btn.getStyleClass().contains("action-btn-view")) {
                        btn.getStyleClass().add("action-btn-view");
                    }
                } else if (bt == javafx.scene.control.ButtonType.CLOSE) {
                    btn.setText("إغلاق");
                    if (!btn.getStyleClass().contains("action-btn-view")) {
                        btn.getStyleClass().add("action-btn-view");
                    }
                } else if (bt == javafx.scene.control.ButtonType.APPLY) {
                    btn.setText("تطبيق");
                    if (!btn.getStyleClass().contains("btn-primary-solid")) {
                        btn.getStyleClass().add("btn-primary-solid");
                    }
                } else if (bt == javafx.scene.control.ButtonType.FINISH) {
                    btn.setText("إنهاء");
                    if (!btn.getStyleClass().contains("btn-primary-solid")) {
                        btn.getStyleClass().add("btn-primary-solid");
                    }
                } else if (bt == javafx.scene.control.ButtonType.NEXT) {
                    btn.setText("التالي");
                } else if (bt == javafx.scene.control.ButtonType.PREVIOUS) {
                    btn.setText("السابق");
                }
            }
        }
    }
}
