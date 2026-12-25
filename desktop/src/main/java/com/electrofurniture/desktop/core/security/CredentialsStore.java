package com.electrofurniture.desktop.core.security;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Properties;

public class CredentialsStore {

    private static final String APP_DIR = "ElectroMeublePro";
    private static final String FILE_NAME = "credentials.dat";
    private static final String KEY_SALT = "EMP-CREDS-2026-v1";
    private static final int GCM_TAG_BITS = 128;
    private static final int IV_LENGTH = 12;

    public static class Credentials {
        public final String storeId;
        public final String username;
        public final String password;
        public Credentials(String storeId, String username, String password) {
            this.storeId = storeId;
            this.username = username;
            this.password = password;
        }
    }

    public static void save(String storeId, String username, String password) throws Exception {
        Properties props = new Properties();
        props.setProperty("storeId", storeId);
        props.setProperty("username", username);
        props.setProperty("password", password);

        StringWriter sw = new StringWriter();
        props.store(sw, null);
        byte[] plain = sw.toString().getBytes(StandardCharsets.UTF_8);

        byte[] key = deriveKey();
        byte[] iv = new byte[IV_LENGTH];
        new SecureRandom().nextBytes(iv);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        SecretKeySpec keySpec = new SecretKeySpec(key, "AES");
        GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_BITS, iv);
        cipher.init(Cipher.ENCRYPT_MODE, keySpec, spec);
        byte[] cipherText = cipher.doFinal(plain);

        byte[] combined = new byte[iv.length + cipherText.length];
        System.arraycopy(iv, 0, combined, 0, iv.length);
        System.arraycopy(cipherText, 0, combined, iv.length, cipherText.length);

        Path dir = getAppDir();
        Files.createDirectories(dir);
        Files.write(dir.resolve(FILE_NAME), Base64.getEncoder().encode(combined));
    }

    public static Credentials load() {
        try {
            Path file = getAppDir().resolve(FILE_NAME);
            if (!Files.exists(file)) return null;

            byte[] combined = Base64.getDecoder().decode(Files.readAllBytes(file));
            if (combined.length < IV_LENGTH + 16) return null;

            byte[] iv = new byte[IV_LENGTH];
            byte[] cipherText = new byte[combined.length - IV_LENGTH];
            System.arraycopy(combined, 0, iv, 0, IV_LENGTH);
            System.arraycopy(combined, IV_LENGTH, cipherText, 0, cipherText.length);

            byte[] key = deriveKey();
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            SecretKeySpec keySpec = new SecretKeySpec(key, "AES");
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_BITS, iv);
            cipher.init(Cipher.DECRYPT_MODE, keySpec, spec);
            byte[] plain = cipher.doFinal(cipherText);

            Properties props = new Properties();
            props.load(new StringReader(new String(plain, StandardCharsets.UTF_8)));

            return new Credentials(
                props.getProperty("storeId", ""),
                props.getProperty("username", ""),
                props.getProperty("password", "")
            );
        } catch (Exception e) {
            return null;
        }
    }

    public static void clear() {
        try {
            Files.deleteIfExists(getAppDir().resolve(FILE_NAME));
        } catch (IOException ignored) {}
    }

    public static boolean exists() {
        return Files.exists(getAppDir().resolve(FILE_NAME));
    }

    private static Path getAppDir() {
        String appData = System.getenv("APPDATA");
        if (appData == null || appData.isBlank()) {
            appData = System.getProperty("user.home");
        }
        return Paths.get(appData, APP_DIR);
    }

    private static byte[] deriveKey() throws Exception {
        String machine = System.getenv("COMPUTERNAME") + "|" + System.getenv("USERNAME") + "|" + KEY_SALT;
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        return md.digest(machine.getBytes(StandardCharsets.UTF_8));
    }
}