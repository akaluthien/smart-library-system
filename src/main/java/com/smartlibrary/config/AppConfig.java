package com.smartlibrary.config;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Uygulama yapılandırma ayarlarını harici config.properties veya varsayılanlardan yükler.
 */
public final class AppConfig {

    private static final Logger LOGGER = Logger.getLogger(AppConfig.class.getName());
    private static final Properties PROPERTIES = new Properties();
    private static String activeSource = "varsayılan";

    static {
        reload();
    }

    private AppConfig() {
    }

    public static synchronized void reload() {
        Path externalPath = Paths.get("config.properties");
        if (Files.isRegularFile(externalPath)) {
            loadFromPath(externalPath);
            return;
        }

        PROPERTIES.clear();
        try (InputStream in = AppConfig.class.getResourceAsStream("/config.properties")) {
            if (in != null) {
                PROPERTIES.load(in);
                activeSource = "classpath:/config.properties";
                return;
            }
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Classpath config.properties okunamadı.", e);
        }

        activeSource = "varsayılan";
        LOGGER.warning("config.properties bulunamadı; varsayılan yapılandırma değerleri kullanılıyor.");
    }

    public static synchronized void loadFromPath(Path path) {
        if (path == null || !Files.isRegularFile(path)) {
            throw new IllegalStateException("Yapılandırma dosyası bulunamadı: " + path);
        }
        PROPERTIES.clear();
        try (InputStream in = Files.newInputStream(path)) {
            PROPERTIES.load(in);
            activeSource = path.toAbsolutePath().toString();
        } catch (IOException e) {
            throw new IllegalStateException("Harici config.properties okunamadı: " + path, e);
        }
    }

    public static String getActiveSource() {
        return activeSource;
    }

    public static String getDbUrl() {
        return getString("db.url",
                "jdbc:mysql://localhost:3306/smart_library?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Europe/Istanbul&characterEncoding=UTF-8");
    }

    public static String getDbUsername() {
        return getString("db.username", "root");
    }

    public static String getDbPassword() {
        return getStringAllowBlank("db.password", "123456");
    }

    public static int getLoanDays() {
        return Math.max(1, getInt("library.loan.days", 14));
    }

    public static int getMaxActiveLoans() {
        return Math.max(1, getInt("library.max_active_loans", 5));
    }

    public static BigDecimal getDailyPenaltyRate() {
        String val = getString("library.penalty.daily_rate", "5.00");
        try {
            return new BigDecimal(val);
        } catch (NumberFormatException e) {
            return new BigDecimal("5.00");
        }
    }

    public static int getNoShowGraceMinutes() {
        return Math.max(1, getInt("library.noshow.grace_minutes", 15));
    }

    public static int getReservationHoldHours() {
        return Math.max(1, getInt("library.reservation.hold_hours", 48));
    }

    private static String getString(String key, String defaultValue) {
        String value = PROPERTIES.getProperty(key);
        return (value == null || value.isBlank()) ? defaultValue : value.trim();
    }

    private static String getStringAllowBlank(String key, String defaultValue) {
        String value = PROPERTIES.getProperty(key);
        return value == null ? defaultValue : value.trim();
    }

    private static int getInt(String key, int defaultValue) {
        String value = PROPERTIES.getProperty(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
