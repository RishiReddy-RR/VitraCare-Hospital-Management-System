package com.hospital.hms.util;

import com.hospital.hms.config.AppConfig;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DatabaseConnection {
    private DatabaseConnection() {}

    public static Connection getConnection() throws SQLException {
        return getConnection(
                AppConfig.dbUrl(),
                AppConfig.dbUser(),
                AppConfig.dbPassword(),
                AppConfig.dbSslMode());
    }

    static Connection getConnection(String url, String user, String password, String sslMode)
            throws SQLException {
        Properties properties = new Properties();
        properties.setProperty("user", user);
        properties.setProperty("password", password);
        properties.setProperty("sslMode", sslMode);
        properties.setProperty("serverTimezone", "UTC");
        return DriverManager.getConnection(url, properties);
    }
}
