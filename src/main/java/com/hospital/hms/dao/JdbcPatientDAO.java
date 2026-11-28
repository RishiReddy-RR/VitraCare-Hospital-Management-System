package com.hospital.hms.dao;

import com.hospital.hms.model.Patient;
import com.hospital.hms.util.DatabaseConnection;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcPatientDAO implements PatientDAO {
    private static final String COLUMNS = "patient_id, full_name, date_of_birth, gender, phone, "
            + "email, address, blood_group, emergency_contact, created_at";

    @Override
    public long insert(Patient patient) throws SQLException {
        String sql = "INSERT INTO patients (full_name, date_of_birth, gender, phone, email, "
                + "address, blood_group, emergency_contact) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindPatient(statement, patient, 1);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Patient insert did not return an ID.");
                return keys.getLong(1);
            }
        }
    }

    @Override
    public Optional<Patient> findById(long id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM patients WHERE patient_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Patient> search(String query) throws SQLException {
        String normalized = query == null ? "" : query.trim();
        String sql = "SELECT " + COLUMNS + " FROM patients WHERE "
                + "(? = '' OR full_name LIKE ? OR phone LIKE ? OR email LIKE ? OR "
                + "(? REGEXP '^[0-9]+$' AND patient_id = CAST(? AS UNSIGNED))) "
                + "ORDER BY full_name, patient_id";
        String pattern = "%" + normalized + "%";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, normalized);
            statement.setString(2, pattern);
            statement.setString(3, pattern);
            statement.setString(4, pattern);
            statement.setString(5, normalized);
            statement.setString(6, normalized);
            try (ResultSet result = statement.executeQuery()) {
                List<Patient> patients = new ArrayList<>();
                while (result.next()) patients.add(map(result));
                return patients;
            }
        }
    }

    @Override
    public boolean update(Patient patient) throws SQLException {
        String sql = "UPDATE patients SET full_name = ?, date_of_birth = ?, gender = ?, phone = ?, "
                + "email = ?, address = ?, blood_group = ?, emergency_contact = ? WHERE patient_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindPatient(statement, patient, 1);
            statement.setLong(9, patient.getId());
            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public boolean delete(long id) throws SQLException {
        String sql = "DELETE FROM patients WHERE patient_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public int count() throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM patients");
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getInt(1);
        }
    }

    private void bindPatient(PreparedStatement statement, Patient patient, int startIndex)
            throws SQLException {
        statement.setString(startIndex, patient.getFullName());
        if (patient.getDateOfBirth() == null) statement.setDate(startIndex + 1, null);
        else statement.setDate(startIndex + 1, Date.valueOf(patient.getDateOfBirth()));
        statement.setString(startIndex + 2, patient.getGender());
        statement.setString(startIndex + 3, patient.getPhone());
        statement.setString(startIndex + 4, patient.getEmail());
        statement.setString(startIndex + 5, patient.getAddress());
        statement.setString(startIndex + 6, patient.getBloodGroup());
        statement.setString(startIndex + 7, patient.getEmergencyContact());
    }

    private Patient map(ResultSet result) throws SQLException {
        Date birthDate = result.getDate("date_of_birth");
        Timestamp createdAt = result.getTimestamp("created_at");
        LocalDate dateOfBirth = birthDate == null ? null : birthDate.toLocalDate();
        LocalDateTime created = createdAt == null ? null : createdAt.toLocalDateTime();
        return new Patient(result.getLong("patient_id"), result.getString("full_name"),
                dateOfBirth, result.getString("gender"), result.getString("phone"),
                result.getString("email"), result.getString("address"),
                result.getString("blood_group"), result.getString("emergency_contact"), created);
    }
}
