package com.electrofurniture.desktop.core.licensing;

import java.net.NetworkInterface;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HexFormat;

public class DeviceFingerprint {

    public static String generate() {
        try {
            StringBuilder sb = new StringBuilder();
            Enumeration<NetworkInterface> nis = NetworkInterface.getNetworkInterfaces();
            for (NetworkInterface ni : Collections.list(nis)) {
                if (ni.isLoopback() || ni.isVirtual() || !ni.isUp()) continue;
                byte[] mac = ni.getHardwareAddress();
                if (mac != null && mac.length > 0) {
                    sb.append(HexFormat.of().formatHex(mac));
                }
            }
            sb.append("|").append(System.getProperty("os.name", ""));
            sb.append("|").append(System.getProperty("os.version", ""));
            sb.append("|").append(System.getProperty("user.name", ""));
            sb.append("|").append(System.getenv("COMPUTERNAME"));

            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(sb.toString().getBytes("UTF-8"));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            return "UNKNOWN-" + System.currentTimeMillis();
        }
    }
}