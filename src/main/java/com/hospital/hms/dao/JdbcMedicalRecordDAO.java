package com.hospital.hms.dao;

import com.hospital.hms.model.MedicalRecord;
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

public final class JdbcMedicalRecordDAO implements MedicalRecordDAO {
    private static final String COLUMNS = "record_id, patient_id, appointment_id, doctor_id, "
            + "diagnosis, symptoms, treatment_details, prescription, medical_notes, record_date, "
            + "follow_up_date, created_at";

    @Override
    public long insert(MedicalRecord record) throws SQLException {
        return inTransaction(connection -> {
            validateReferences(connection, record);
            String sql = "INSERT INTO medical_records (patient_id, appointment_id, doctor_id, diagnosis, "
                    + "symptoms, treatment_details, prescription, medical_notes, record_date, follow_up_date) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement statement = connection.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS)) {
                bind(statement, record);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Medical record insert did not return an ID.");
                    return keys.getLong(1);
                }
            }
        });
    }

    @Override
    public Optional<MedicalRecord> findById(long id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM medical_records WHERE record_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        }
    }

    @Override
    public List<MedicalRecord> search(String query) throws SQLException {
        String normalized = query == null ? "" : query.trim();
        String pattern = "%" + normalized + "%";
        String sql = "SELECT " + COLUMNS + " FROM medical_records WHERE ? = '' "
                + "OR CAST(record_id AS CHAR) LIKE ? OR CAST(patient_id AS CHAR) LIKE ? "
                + "ORDER BY record_date DESC, record_id DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, normalized);
            statement.setString(2, pattern);
            statement.setString(3, pattern);
            try (ResultSet result = statement.executeQuery()) {
                List<MedicalRecord> records = new ArrayList<>();
                while (result.next()) records.add(map(result));
                return records;
            }
        }
    }

    @Override
    public List<MedicalRecord> historyForPatient(long patientId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM medical_records WHERE patient_id = ? "
                + "ORDER BY record_date DESC, record_id DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, patientId);
            try (ResultSet result = statement.executeQuery()) {
                List<MedicalRecord> records = new ArrayList<>();
                while (result.next()) records.add(map(result));
                return records;
            }
        }
    }

    @Override
    public boolean update(MedicalRecord record) throws SQLException {
        return inTransaction(connection -> {
            validateReferences(connection, record);
            String sql = "UPDATE medical_records SET patient_id = ?, appointment_id = ?, doctor_id = ?, "
                    + "diagnosis = ?, symptoms = ?, treatment_details = ?, prescription = ?, "
                    + "medical_notes = ?, record_date = ?, follow_up_date = ? WHERE record_id = ?";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                bind(statement, record);
                statement.setLong(11, record.getId());
                return statement.executeUpdate() > 0;
            }
        });
    }

    @Override
    public boolean delete(long id) throws SQLException {
        String sql = "DELETE FROM medical_records WHERE record_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public int count() throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM medical_records");
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getInt(1);
        }
    }

    private void validateReferences(Connection connection, MedicalRecord record) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT patient_id FROM patients WHERE patient_id = ?")) {
            statement.setLong(1, record.getPatientId());
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new IllegalArgumentException("The selected patient does not exist.");
            }
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT doctor_id FROM doctors WHERE doctor_id = ?")) {
            statement.setLong(1, record.getDoctorId());
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new IllegalArgumentException("The selected doctor does not exist.");
            }
        }
        if (record.getAppointmentId() != null) {
            String sql = "SELECT patient_id, doctor_id FROM appointments WHERE appointment_id = ?";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, record.getAppointmentId());
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) throw new IllegalArgumentException("The selected appointment does not exist.");
                    if (result.getLong("patient_id") != record.getPatientId()
                            || result.getLong("doctor_id") != record.getDoctorId()) {
                        throw new IllegalArgumentException(
                                "The appointment must belong to the selected patient and doctor.");
                    }
                }
            }
        }
    }

    private void bind(PreparedStatement statement, MedicalRecord record) throws SQLException {
        statement.setLong(1, record.getPatientId());
        if (record.getAppointmentId() == null) statement.setNull(2, java.sql.Types.BIGINT);
        else statement.setLong(2, record.getAppointmentId());
        statement.setLong(3, record.getDoctorId());
        statement.setString(4, record.getDiagnosis());
        statement.setString(5, record.getSymptoms());
        statement.setString(6, record.getTreatmentDetails());
        statement.setString(7, record.getPrescription());
        statement.setString(8, record.getMedicalNotes());
        statement.setDate(9, Date.valueOf(record.getRecordDate()));
        if (record.getFollowUpDate() == null) statement.setNull(10, java.sql.Types.DATE);
        else statement.setDate(10, Date.valueOf(record.getFollowUpDate()));
    }

    private MedicalRecord map(ResultSet result) throws SQLException {
        Date followUp = result.getDate("follow_up_date");
        Timestamp createdAt = result.getTimestamp("created_at");
        LocalDateTime created = createdAt == null ? null : createdAt.toLocalDateTime();
        long appointmentValue = result.getLong("appointment_id");
        Long appointmentId = result.wasNull() ? null : appointmentValue;
        return new MedicalRecord(result.getLong("record_id"), result.getLong("patient_id"),
                appointmentId, result.getLong("doctor_id"),
                result.getString("diagnosis"), result.getString("symptoms"),
                result.getString("treatment_details"), result.getString("prescription"),
                result.getString("medical_notes"), result.getDate("record_date").toLocalDate(),
                followUp == null ? null : followUp.toLocalDate(), created);
    }

    private <T> T inTransaction(SqlWork<T> work) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                T result = work.run(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    @FunctionalInterface
    private interface SqlWork<T> {
        T run(Connection connection) throws SQLException;
    }
}
