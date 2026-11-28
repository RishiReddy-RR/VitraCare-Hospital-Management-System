package com.hospital.hms.dao;

import com.hospital.hms.model.Admin;
import com.hospital.hms.util.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AdminDAO {
    public Admin findByUsername(String username) throws SQLException {
        String sql = "SELECT admin_id, username, password_hash, full_name, role, created_at "
                + "FROM admins WHERE LOWER(username) = LOWER(?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) return null;
                return new Admin(
                        rs.getLong("admin_id"),
                        rs.getString("username"),
                        rs.getString("full_name"),
                        rs.getString("role"),
                        rs.getTimestamp("created_at").toInstant());
            }
        }
    }

    public String findPasswordHash(String username) throws SQLException {
        String sql = "SELECT password_hash FROM admins WHERE LOWER(username) = LOWER(?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? rs.getString("password_hash") : null;
            }
        }
    }
}
