package com.electrofurniture.desktop.core.licensing;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

public class InstallationIdStore {

    private static final String APP_DIR = "ElectroMeublePro";
    private static final String FILE_NAME = "installation.id";

    public static String getOrCreate() {
        try {
            Path file = getPath();
            if (Files.exists(file)) {
                String content = Files.readString(file).trim();
                if (!content.isEmpty()) return content;
            }
            String id = UUID.randomUUID().toString();
            Files.createDirectories(file.getParent());
            Files.writeString(file, id);
            return id;
        } catch (IOException e) {
            return "fallback-" + UUID.randomUUID();
        }
    }

    private static Path getPath() {
        String appData = System.getenv("APPDATA");
        if (appData == null || appData.isBlank()) {
            appData = System.getProperty("user.home");
        }
        return Paths.get(appData, APP_DIR, FILE_NAME);
    }
}