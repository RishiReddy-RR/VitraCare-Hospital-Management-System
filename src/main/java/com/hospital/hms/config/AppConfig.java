package com.hospital.hms.config;

import java.util.Locale;

public final class AppConfig {
    private AppConfig() {}

    public static String getenv(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    public static boolean demoMode() {
        return isDemoMode(System.getenv("HMS_DEMO_MODE"));
    }

    static boolean isDemoMode(String configuredValue) {
        return configuredValue != null && Boolean.parseBoolean(configuredValue.trim());
    }

    public static String dbUrl() {
        return getenv("HMS_DB_URL", "jdbc:mysql://localhost:3306/hospital_management");
    }

    public static String dbUser() {
        return getenv("HMS_DB_USER", "hms_app");
    }

    public static String dbPassword() {
        return getenv("HMS_DB_PASSWORD", "");
    }

    public static String dbSslMode() {
        return getenv("HMS_DB_SSL_MODE", "VERIFY_IDENTITY");
    }

    public static void normalize() {
        Locale.setDefault(Locale.US);
    }
}
