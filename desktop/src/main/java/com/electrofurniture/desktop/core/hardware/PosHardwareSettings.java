package com.electrofurniture.desktop.core.hardware;

import javafx.print.PageLayout;
import javafx.print.PageOrientation;
import javafx.print.Paper;
import javafx.print.Printer;
import javafx.print.PrinterJob;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.print.PrintService;
import javax.print.PrintServiceLookup;
import java.awt.Toolkit;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;

/**
 * Manages local hardware configuration for the Desktop POS:
 * - Receipt / Invoice Printers (System USB, Thermal 80mm / 58mm, Network ESC/POS)
 * - Barcode Scanners (USB HID, Virtual COM, Wi-Fi listener, IP Gun, Android Phone)
 */
public class PosHardwareSettings {

    private static final Logger log = LoggerFactory.getLogger(PosHardwareSettings.class);
    private static final PosHardwareSettings INSTANCE = new PosHardwareSettings();

    private final Preferences prefs = Preferences.userNodeForPackage(PosHardwareSettings.class);

    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
    // KEYS
    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
    private static final String KEY_PRINTER_NAME = "hw.printer.name";
    private static final String KEY_PRINTER_TYPE = "hw.printer.type"; // THERMAL_80, THERMAL_58, STANDARD_A4
    private static final String KEY_PRINTER_CONN = "hw.printer.connection"; // LOCAL_USB, NETWORK_LAN
    private static final String KEY_PRINTER_IP = "hw.printer.ip";
    private static final String KEY_PRINTER_PORT = "hw.printer.port";
    private static final String KEY_AUTO_PRINT = "hw.printer.autoPrint";
    private static final String KEY_AUTO_CUT = "hw.printer.autoCut";
    private static final String KEY_DRAWER_KICK = "hw.printer.drawerKick";
    private static final String KEY_PRINT_COPIES = "hw.printer.copies";

    private static final String KEY_SCANNER_MODE = "hw.scanner.mode"; // USB_HID, USB_COM, USB_ADB, WIFI_RECEIVER, WIFI_IP
    private static final String KEY_SCANNER_COM = "hw.scanner.comPort";
    private static final String KEY_SCANNER_BAUD = "hw.scanner.baudRate";
    private static final String KEY_SCANNER_WIFI_SERVER = "hw.scanner.wifiServerEnabled";
    private static final String KEY_SCANNER_WIFI_PORT = "hw.scanner.wifiServerPort";
    private static final String KEY_SCANNER_IP = "hw.scanner.ip";
    private static final String KEY_SCANNER_IP_PORT = "hw.scanner.ipPort";
    private static final String KEY_SCANNER_AUTO_ADD = "hw.scanner.autoAdd";
    private static final String KEY_SCANNER_BEEP = "hw.scanner.beep";
    private static final String KEY_SCANNER_PREFIX = "hw.scanner.prefix";
    private static final String KEY_SCANNER_SUFFIX = "hw.scanner.suffix";

    public static PosHardwareSettings getInstance() {
        return INSTANCE;
    }

    private PosHardwareSettings() {
    }

    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
    // PRINTER GETTERS / SETTERS
    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•

    public String getPrinterName() {
        return prefs.get(KEY_PRINTER_NAME, getDefaultPrinterName());
    }

    public void setPrinterName(String val) {
        prefs.put(KEY_PRINTER_NAME, val != null ? val : "");
    }

    public String getPrinterType() {
        return prefs.get(KEY_PRINTER_TYPE, "THERMAL_80");
    }

    public void setPrinterType(String val) {
        prefs.put(KEY_PRINTER_TYPE, val != null ? val : "THERMAL_80");
    }

    public String getPrinterConnection() {
        return prefs.get(KEY_PRINTER_CONN, "LOCAL_USB");
    }

    public void setPrinterConnection(String val) {
        prefs.put(KEY_PRINTER_CONN, val != null ? val : "LOCAL_USB");
    }

    public String getNetworkPrinterIp() {
        return prefs.get(KEY_PRINTER_IP, "192.168.1.200");
    }

    public void setNetworkPrinterIp(String val) {
        prefs.put(KEY_PRINTER_IP, val != null ? val : "");
    }

    public int getNetworkPrinterPort() {
        return prefs.getInt(KEY_PRINTER_PORT, 9100);
    }

    public void setNetworkPrinterPort(int val) {
        prefs.putInt(KEY_PRINTER_PORT, val > 0 ? val : 9100);
    }

    public boolean isAutoPrintOnSale() {
        return prefs.getBoolean(KEY_AUTO_PRINT, true);
    }

    public void setAutoPrintOnSale(boolean val) {
        prefs.putBoolean(KEY_AUTO_PRINT, val);
    }

    public boolean isAutoCutPaper() {
        return prefs.getBoolean(KEY_AUTO_CUT, true);
    }

    public void setAutoCutPaper(boolean val) {
        prefs.putBoolean(KEY_AUTO_CUT, val);
    }

    public boolean isOpenCashDrawer() {
        return prefs.getBoolean(KEY_DRAWER_KICK, true);
    }

    public void setOpenCashDrawer(boolean val) {
        prefs.putBoolean(KEY_DRAWER_KICK, val);
    }

    public int getPrintCopies() {
        return prefs.getInt(KEY_PRINT_COPIES, 1);
    }

    public void setPrintCopies(int val) {
        prefs.putInt(KEY_PRINT_COPIES, Math.max(1, val));
    }

    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
    // BARCODE SCANNER GETTERS / SETTERS
    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•

    public String getScannerConnectionMode() {
        return prefs.get(KEY_SCANNER_MODE, "USB_HID");
    }

    public void setScannerConnectionMode(String val) {
        prefs.put(KEY_SCANNER_MODE, val != null ? val : "USB_HID");
    }

    public String getScannerComPort() {
        return prefs.get(KEY_SCANNER_COM, "COM1");
    }

    public void setScannerComPort(String val) {
        prefs.put(KEY_SCANNER_COM, val != null ? val : "COM1");
    }

    public int getScannerBaudRate() {
        return prefs.getInt(KEY_SCANNER_BAUD, 9600);
    }

    public void setScannerBaudRate(int val) {
        prefs.putInt(KEY_SCANNER_BAUD, val > 0 ? val : 9600);
    }

    public boolean isWifiScannerServerEnabled() {
        return prefs.getBoolean(KEY_SCANNER_WIFI_SERVER, true);
    }

    public void setWifiScannerServerEnabled(boolean val) {
        prefs.putBoolean(KEY_SCANNER_WIFI_SERVER, val);
    }

    public int getWifiScannerPort() {
        return prefs.getInt(KEY_SCANNER_WIFI_PORT, 8088);
    }

    public void setWifiScannerPort(int val) {
        prefs.putInt(KEY_SCANNER_WIFI_PORT, val > 0 ? val : 8088);
    }

    public String getNetworkScannerIp() {
        return prefs.get(KEY_SCANNER_IP, "192.168.1.150");
    }

    public void setNetworkScannerIp(String val) {
        prefs.put(KEY_SCANNER_IP, val != null ? val : "");
    }

    public int getNetworkScannerPort() {
        return prefs.getInt(KEY_SCANNER_IP_PORT, 9100);
    }

    public void setNetworkScannerPort(int val) {
        prefs.putInt(KEY_SCANNER_IP_PORT, val > 0 ? val : 9100);
    }

    public boolean isAutoAddToCart() {
        return prefs.getBoolean(KEY_SCANNER_AUTO_ADD, true);
    }

    public void setAutoAddToCart(boolean val) {
        prefs.putBoolean(KEY_SCANNER_AUTO_ADD, val);
    }

    public boolean isBeepOnScan() {
        return prefs.getBoolean(KEY_SCANNER_BEEP, true);
    }

    public void setBeepOnScan(boolean val) {
        prefs.putBoolean(KEY_SCANNER_BEEP, val);
    }

    public String getScannerPrefix() {
        return prefs.get(KEY_SCANNER_PREFIX, "");
    }

    public void setScannerPrefix(String val) {
        prefs.put(KEY_SCANNER_PREFIX, val != null ? val : "");
    }

    public String getScannerSuffix() {
        return prefs.get(KEY_SCANNER_SUFFIX, "ENTER");
    }

    public void setScannerSuffix(String val) {
        prefs.put(KEY_SCANNER_SUFFIX, val != null ? val : "ENTER");
    }

    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
    // HARDWARE DISCOVERY & TESTING
    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•

    /**
     * Lists all installed printers on the system.
     */
    public List<String> getAvailablePrinters() {
        List<String> list = new ArrayList<>();
        try {
            for (Printer p : Printer.getAllPrinters()) {
                if (p != null && p.getName() != null && !list.contains(p.getName())) {
                    list.add(p.getName());
                }
            }
        } catch (Exception e) {
            log.warn("JavaFX Printer discovery failed: {}", e.getMessage());
        }

        if (list.isEmpty()) {
            try {
                PrintService[] services = PrintServiceLookup.lookupPrintServices(null, null);
                for (PrintService s : services) {
                    if (s != null && s.getName() != null && !list.contains(s.getName())) {
                        list.add(s.getName());
                    }
                }
            } catch (Exception e) {
                log.warn("PrintServiceLookup failed: {}", e.getMessage());
            }
        }

        if (list.isEmpty()) {
            list.add("Ø§Ù„Ø·Ø§Ø¨Ø¹Ø© Ø§Ù„Ø§ÙØªØ±Ø§Ø¶ÙŠØ© Ù„Ù„Ù†Ø¸Ø§Ù… (Default)");
        }
        return list;
    }

    public String getDefaultPrinterName() {
        try {
            Printer def = Printer.getDefaultPrinter();
            if (def != null && def.getName() != null) {
                return def.getName();
            }
            PrintService defService = PrintServiceLookup.lookupDefaultPrintService();
            if (defService != null) {
                return defService.getName();
            }
        } catch (Exception e) {
            log.warn("Get default printer failed: {}", e.getMessage());
        }
        return "Ø§Ù„Ø·Ø§Ø¨Ø¹Ø© Ø§Ù„Ø§ÙØªØ±Ø§Ø¶ÙŠØ© Ù„Ù„Ù†Ø¸Ø§Ù…";
    }

    /**
     * Test connection to a network TCP device (printer or barcode scanner).
     */
    public boolean testSocketConnection(String host, int port, int timeoutMs) {
        if (host == null || host.isBlank() || port <= 0) return false;
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host.trim(), port), timeoutMs);
            return socket.isConnected();
        } catch (Exception e) {
            log.warn("Socket connect failed to {}:{} -> {}", host, port, e.getMessage());
            return false;
        }
    }

    /**
     * Plays a notification beep sound if enabled.
     */
    public void playScanBeep() {
        try {
            Toolkit.getDefaultToolkit().beep();
        } catch (Exception ignored) {
        }
    }

    /**
     * Executes a test print receipt with store details.
     */
    public String executeTestPrint(String storeName, String phone, String address, String header, String footer) {
        String connType = getPrinterConnection();
        String dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        if ("NETWORK_LAN".equalsIgnoreCase(connType)) {
            String ip = getNetworkPrinterIp();
            int port = getNetworkPrinterPort();
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(ip, port), 3000);
                OutputStream out = socket.getOutputStream();

                // ESC/POS Init: ESC @
                out.write(new byte[]{0x1B, 0x40});
                // Center Align: ESC a 1
                out.write(new byte[]{0x1B, 0x61, 0x01});
                
                String content = "================================\n"
                        + "   " + (storeName.isBlank() ? "ELECTROMEUBLE PRO" : storeName) + "\n"
                        + "   " + (phone.isBlank() ? "" : "Ø§Ù„Ù‡Ø§ØªÙ: " + phone) + "\n"
                        + "   " + (address.isBlank() ? "" : address) + "\n"
                        + "================================\n"
                        + "   *** ÙØ§ØªÙˆØ±Ø© ØªØ¬Ø±ÙŠØ¨ÙŠØ© (TEST) ***   \n"
                        + "Ø§Ù„ØªØ§Ø±ÙŠØ®: " + dateStr + "\n"
                        + "Ø§Ù„Ø­Ø§Ù„Ø©: Ø§Ù„Ø·Ø§Ø¨Ø¹Ø© Ù…ØªØµÙ„Ø© ÙˆØ¬Ø§Ù‡Ø²Ø© Ù„Ù„Ø¹Ù…Ù„ Ø¨Ù†Ø¬Ø§Ø­\n"
                        + "--------------------------------\n"
                        + (header.isBlank() ? "" : header + "\n")
                        + "Ø¹Ù†ØµØ± ØªØ¬Ø±ÙŠØ¨ÙŠ 1        1 x 1,500 Ø¯Ø¬\n"
                        + "Ø¹Ù†ØµØ± ØªØ¬Ø±ÙŠØ¨ÙŠ 2        2 x 3,000 Ø¯Ø¬\n"
                        + "--------------------------------\n"
                        + "Ø§Ù„Ù…Ø¬Ù…ÙˆØ¹ Ø§Ù„ØªØ¬Ø±ÙŠØ¨ÙŠ:      7,500 Ø¯Ø¬\n"
                        + "================================\n"
                        + (footer.isBlank() ? "Ø´ÙƒØ±Ø§Ù‹ Ù„ØªØ¹Ø§Ù…Ù„ÙƒÙ… Ù…Ø¹Ù†Ø§" : footer) + "\n\n\n\n";

                out.write(content.getBytes(StandardCharsets.UTF_8));

                if (isAutoCutPaper()) {
                    // GS V 65 0 (Cut paper)
                    out.write(new byte[]{0x1D, 0x56, 0x41, 0x10});
                }
                if (isOpenCashDrawer()) {
                    // ESC p 0 25 250 (Kick drawer)
                    out.write(new byte[]{0x1B, 0x70, 0x00, 0x19, (byte) 0xFA});
                }
                out.flush();
                return "âœ… ØªÙ… Ø¥Ø±Ø³Ø§Ù„ ØµÙØ­Ø© Ø§Ù„Ø§Ø®ØªØ¨Ø§Ø± Ø¨Ù†Ø¬Ø§Ø­ Ø¥Ù„Ù‰ Ø·Ø§Ø¨Ø¹Ø© Ø§Ù„Ø´Ø¨ÙƒØ© (" + ip + ":" + port + ")";
            } catch (Exception e) {
                log.error("Network test print failed", e);
                return "âŒ ØªØ¹Ø°Ø± Ø§Ù„Ø§ØªØµØ§Ù„ Ø¨Ø·Ø§Ø¨Ø¹Ø© Ø§Ù„Ø´Ø¨ÙƒØ© (" + ip + ":" + port + "): " + e.getMessage();
            }
        } else {
            // Local / USB System Printer via JavaFX PrinterJob
            try {
                String targetPrinterName = getPrinterName();
                Printer selectedPrinter = null;
                for (Printer p : Printer.getAllPrinters()) {
                    if (p.getName().equalsIgnoreCase(targetPrinterName)) {
                        selectedPrinter = p;
                        break;
                    }
                }
                if (selectedPrinter == null) {
                    selectedPrinter = Printer.getDefaultPrinter();
                }

                PrinterJob job = selectedPrinter != null 
                        ? PrinterJob.createPrinterJob(selectedPrinter) 
                        : PrinterJob.createPrinterJob();

                if (job == null) {
                    return "âš ï¸ ØªØ¹Ø°Ø± Ø¥Ù†Ø´Ø§Ø¡ Ù…Ù‡Ù…Ø© Ø·Ø¨Ø§Ø¹Ø©. ØªØ£ÙƒØ¯ Ù…Ù† ØªØ«Ø¨ÙŠØª Ù…Ø´ØºÙ„ Ø§Ù„Ø·Ø§Ø¨Ø¹Ø© Ø¹Ù„Ù‰ Ø§Ù„ÙˆÙŠÙ†Ø¯ÙˆØ².";
                }

                // Build a clean receipt test Node
                VBox receiptBox = new VBox(6);
                receiptBox.setStyle("-fx-background-color: white; -fx-padding: 20; -fx-alignment: center; -fx-font-family: 'Almarai', Arial, sans-serif;");
                receiptBox.setPrefWidth(280);

                Label lblStore = new Label(storeName.isBlank() ? "Ø¥Ù„ÙƒØªØ±Ùˆ Ø£Ø«Ø§Ø« Ø¨Ø±ÙÙˆ" : storeName);
                lblStore.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");

                Label lblSubtitle = new Label("ðŸ–¨ ØµÙØ­Ø© Ø§Ø®ØªØ¨Ø§Ø± Ø§Ù„Ø·Ø§Ø¨Ø¹Ø© Ø§Ù„ØªØ¬Ø±ÙŠØ¨ÙŠØ©");
                lblSubtitle.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #1E6BFF;");

                Label lblDivider1 = new Label("â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€");
                lblDivider1.setStyle("-fx-text-fill: #64748B;");

                Label lblInfo = new Label("Ø§Ù„ØªØ§Ø±ÙŠØ®: " + dateStr + "\nØ§Ù„Ø·Ø§Ø¨Ø¹Ø©: " + (selectedPrinter != null ? selectedPrinter.getName() : "Ø§Ù„Ø§ÙØªØ±Ø§Ø¶ÙŠØ©") + "\nØ§Ù„Ù†ÙˆØ¹: " + getPrinterType());
                lblInfo.setStyle("-fx-font-size: 11px; -fx-text-fill: #334155;");

                Label lblDivider2 = new Label("â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€");
                lblDivider2.setStyle("-fx-text-fill: #64748B;");

                Label lblStatus = new Label("âœ… Ø§Ù„Ø·Ø§Ø¨Ø¹Ø© ØªØ¹Ù…Ù„ Ø¨Ø´ÙƒÙ„ Ù…Ø«Ø§Ù„ÙŠ ÙˆØ¬Ø§Ù‡Ø²Ø© Ù„Ø·Ø¨Ø§Ø¹Ø© Ø§Ù„ÙÙˆØ§ØªÙŠØ±");
                lblStatus.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #10B981; -fx-wrap-text: true;");

                Label lblFoot = new Label(footer.isBlank() ? "Ø´ÙƒØ±Ù‹Ø§ Ù„ØªØ¹Ø§Ù…Ù„ÙƒÙ… Ù…Ø¹Ù†Ø§" : footer);
                lblFoot.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B; -fx-alignment: center;");

                receiptBox.getChildren().addAll(lblStore, lblSubtitle, lblDivider1, lblInfo, lblDivider2, lblStatus, lblFoot);

                // Setup page layout
                PageLayout pageLayout = job.getPrinter().createPageLayout(
                        Paper.A4, PageOrientation.PORTRAIT, Printer.MarginType.DEFAULT
                );
                job.getJobSettings().setPageLayout(pageLayout);

                boolean printed = job.printPage(receiptBox);
                if (printed) {
                    job.endJob();
                    return "âœ… ØªÙ… Ø¥Ø±Ø³Ø§Ù„ Ø§Ù„ÙØ§ØªÙˆØ±Ø© Ø§Ù„ØªØ¬Ø±ÙŠØ¨ÙŠØ© Ø¨Ù†Ø¬Ø§Ø­ Ø¥Ù„Ù‰: " + (selectedPrinter != null ? selectedPrinter.getName() : "Ø·Ø§Ø¨Ø¹Ø© Ø§Ù„Ù†Ø¸Ø§Ù…");
                } else {
                    return "âš ï¸ Ø£Ù„ØºÙŠØª Ù…Ù‡Ù…Ø© Ø§Ù„Ø·Ø¨Ø§Ø¹Ø© Ø£Ùˆ Ù„Ù… ØªÙƒØªÙ…Ù„.";
                }
            } catch (Exception e) {
                log.error("Local test print failed", e);
                return "âŒ Ø®Ø·Ø£ Ø£Ø«Ù†Ø§Ø¡ Ø§Ù„Ø·Ø¨Ø§Ø¹Ø©: " + e.getMessage();
            }
        }
    }
}

