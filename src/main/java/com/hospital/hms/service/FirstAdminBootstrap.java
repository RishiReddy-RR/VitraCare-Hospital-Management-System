package com.hospital.hms.service;

import com.hospital.hms.dao.AdminDAO;
import com.hospital.hms.exception.AuthenticationException;
import com.hospital.hms.model.Admin;
import com.hospital.hms.util.DatabaseConnection;
import com.hospital.hms.util.PasswordHasher;
import java.io.Console;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;

public final class FirstAdminBootstrap {
    private FirstAdminBootstrap() {}

    public static void main(String[] args) throws Exception {
        Console console = System.console();
        if (console == null) {
            throw new IllegalStateException(
                    "Run this command from an interactive terminal so the password stays hidden.");
        }

        String fullName = console.readLine("Administrator full name [System Administrator]: ");
        if (fullName == null || fullName.isBlank()) {
            fullName = "System Administrator";
        }

        char[] password = console.readPassword("Choose administrator password: ");
        char[] confirmation = null;
        try {
            if (password == null || password.length == 0) {
                throw new IllegalArgumentException("The password must not be empty.");
            }
            confirmation = console.readPassword("Confirm administrator password: ");
            if (confirmation == null || !Arrays.equals(password, confirmation)) {
                throw new IllegalArgumentException("The passwords did not match.");
            }
            createFirstAdmin(fullName, password);
        } finally {
            if (password != null) Arrays.fill(password, '\0');
            if (confirmation != null) Arrays.fill(confirmation, '\0');
        }
    }

    private static void createFirstAdmin(String fullName, char[] password)
            throws SQLException, AuthenticationException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement =
                             connection.prepareStatement("SELECT admin_id FROM admins FOR UPDATE");
                     ResultSet results = statement.executeQuery()) {
                    if (results.next()) {
                        throw new IllegalStateException(
                                "Refusing to insert: the admins table is not empty.");
                    }
                }

                String passwordHash = PasswordHasher.hash(password);
                String insert = "INSERT INTO admins (username, password_hash, full_name, role) "
                        + "VALUES (?, ?, ?, ?)";
                try (PreparedStatement statement = connection.prepareStatement(insert)) {
                    statement.setString(1, "admin");
                    statement.setString(2, passwordHash);
                    statement.setString(3, fullName);
                    statement.setString(4, "Administrator");
                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("The administrator row was not inserted.");
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            }
        }

        try {
            Admin admin = new AuthenticationService(new AdminDAO(), false)
                    .authenticate("admin", password);
            System.out.println("First administrator created and authentication verified for "
                    + admin.getUsername() + ".");
        } catch (AuthenticationException e) {
            throw new IllegalStateException(
                    "The administrator row was inserted, but authentication verification failed. "
                            + "Do not rerun this bootstrap; check the database configuration.", e);
        }
    }
}
