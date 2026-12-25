package com.electrofurniture.desktop.core.i18n;

import javafx.geometry.NodeOrientation;
import javafx.scene.Node;
import javafx.scene.Scene;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class I18n {

    private static Locale currentLocale = Locale.forLanguageTag("ar");
    private static ResourceBundle bundle = ResourceBundle.getBundle("i18n.messages", currentLocale);
    private static final List<Consumer<Locale>> listeners = new CopyOnWriteArrayList<>();

    public static String get(String key) {
        try {
            return bundle.getString(key);
        } catch (MissingResourceException e) {
            return "!" + key + "!";
        }
    }

    public static String get(String key, Object... args) {
        String msg = get(key);
        if (args != null && args.length > 0) {
            return java.text.MessageFormat.format(msg, args);
        }
        return msg;
    }

    public static Locale getLocale() {
        return currentLocale;
    }

    public static void setLocale(Locale locale) {
        currentLocale = locale;
        bundle = ResourceBundle.getBundle("i18n.messages", currentLocale);
        for (Consumer<Locale> listener : listeners) {
            listener.accept(currentLocale);
        }
    }

    public static boolean isRtl() {
        return "ar".equalsIgnoreCase(currentLocale.getLanguage());
    }

    public static void applyOrientation(Node node) {
        if (node != null) {
            node.setNodeOrientation(isRtl() ? NodeOrientation.RIGHT_TO_LEFT : NodeOrientation.LEFT_TO_RIGHT);
        }
    }

    public static void applyOrientation(Scene scene) {
        if (scene != null && scene.getRoot() != null) {
            scene.getRoot().setNodeOrientation(isRtl() ? NodeOrientation.RIGHT_TO_LEFT : NodeOrientation.LEFT_TO_RIGHT);
        }
    }

    public static void addListener(Consumer<Locale> listener) {
        listeners.add(listener);
    }

    public static void removeListener(Consumer<Locale> listener) {
        listeners.remove(listener);
    }
}
