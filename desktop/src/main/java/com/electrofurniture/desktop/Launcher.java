package com.electrofurniture.desktop;

/**
 * Bootstrap launcher for JavaFX application packaging.
 * Bypasses the JavaFX module check when running from a shaded/fat JAR.
 */
public class Launcher {
    public static void main(String[] args) {
        DesktopApp.main(args);
    }
}
