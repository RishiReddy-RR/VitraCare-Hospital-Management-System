package com.hospital.hms.dao;

import com.hospital.hms.model.Doctor;
import com.hospital.hms.util.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcDoctorDAO implements DoctorDAO {
    private static final String COLUMNS = "doctor_id, full_name, gender, specialization, "
            + "qualification, experience_years, phone, email, consultation_fee, available, "
            + "department, created_at";

    @Override
    public long insert(Doctor doctor) throws SQLException {
        String sql = "INSERT INTO doctors (full_name, gender, specialization, qualification, "
                + "experience_years, phone, email, consultation_fee, available, department) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindDoctor(statement, doctor);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Doctor insert did not return an ID.");
                return keys.getLong(1);
            }
        }
    }

    @Override
    public Optional<Doctor> findById(long id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM doctors WHERE doctor_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Doctor> search(String query, String specialization) throws SQLException {
        String normalized = query == null ? "" : query.trim();
        String selectedSpecialization = specialization == null ? "" : specialization.trim();
        String pattern = "%" + normalized + "%";
        String sql = "SELECT " + COLUMNS + " FROM doctors WHERE "
                + "(? = '' OR full_name LIKE ? OR specialization LIKE ? OR department LIKE ? "
                + "OR phone LIKE ? OR email LIKE ? OR "
                + "(? REGEXP '^[0-9]+$' AND doctor_id = CAST(? AS UNSIGNED))) "
                + "AND (? = '' OR specialization = ?) ORDER BY full_name, doctor_id";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, normalized);
            statement.setString(2, pattern);
            statement.setString(3, pattern);
            statement.setString(4, pattern);
            statement.setString(5, pattern);
            statement.setString(6, pattern);
            statement.setString(7, normalized);
            statement.setString(8, normalized);
            statement.setString(9, selectedSpecialization);
            statement.setString(10, selectedSpecialization);
            try (ResultSet result = statement.executeQuery()) {
                List<Doctor> doctors = new ArrayList<>();
                while (result.next()) doctors.add(map(result));
                return doctors;
            }
        }
    }

    @Override
    public boolean update(Doctor doctor) throws SQLException {
        String sql = "UPDATE doctors SET full_name = ?, gender = ?, specialization = ?, "
                + "qualification = ?, experience_years = ?, phone = ?, email = ?, "
                + "consultation_fee = ?, available = ?, department = ? WHERE doctor_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindDoctor(statement, doctor);
            statement.setLong(11, doctor.getId());
            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public boolean updateAvailability(long id, boolean available) throws SQLException {
        String sql = "UPDATE doctors SET available = ? WHERE doctor_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBoolean(1, available);
            statement.setLong(2, id);
            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public boolean delete(long id) throws SQLException {
        String sql = "DELETE FROM doctors WHERE doctor_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public int count() throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM doctors");
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getInt(1);
        }
    }

    private void bindDoctor(PreparedStatement statement, Doctor doctor) throws SQLException {
        statement.setString(1, doctor.getFullName());
        statement.setString(2, doctor.getGender());
        statement.setString(3, doctor.getSpecialization());
        statement.setString(4, doctor.getQualification());
        statement.setInt(5, doctor.getExperienceYears());
        statement.setString(6, doctor.getPhone());
        statement.setString(7, doctor.getEmail());
        statement.setBigDecimal(8, doctor.getConsultationFee());
        statement.setBoolean(9, doctor.isAvailable());
        statement.setString(10, doctor.getDepartment());
    }

    private Doctor map(ResultSet result) throws SQLException {
        Timestamp createdAt = result.getTimestamp("created_at");
        LocalDateTime created = createdAt == null ? null : createdAt.toLocalDateTime();
        return new Doctor(result.getLong("doctor_id"), result.getString("full_name"),
                result.getString("gender"), result.getString("specialization"),
                result.getString("qualification"), result.getInt("experience_years"),
                result.getString("phone"), result.getString("email"),
                result.getBigDecimal("consultation_fee"), result.getBoolean("available"),
                result.getString("department"), created);
    }
}
