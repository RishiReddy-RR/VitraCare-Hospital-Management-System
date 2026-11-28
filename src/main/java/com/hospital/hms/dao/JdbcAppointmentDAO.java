package com.hospital.hms.dao;

import com.hospital.hms.model.Appointment;
import com.hospital.hms.model.AppointmentStatus;
import com.hospital.hms.model.AppointmentSummary;
import com.hospital.hms.util.DatabaseConnection;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcAppointmentDAO implements AppointmentDAO {
    private static final String APPOINTMENT_COLUMNS = "appointment_id, patient_id, doctor_id, "
            + "appointment_date, appointment_time, duration_minutes, reason, status, created_at";

    @Override
    public long book(Appointment appointment) throws SQLException {
        return inTransaction(connection -> {
            lockAvailableDoctor(connection, appointment.getDoctorId());
            requirePatient(connection, appointment.getPatientId());
            requireNoConflict(connection, appointment.getPatientId(), appointment.getDoctorId(), appointment.getDate(),
                    appointment.getTime(), appointment.getDurationMinutes(), 0);
            String sql = "INSERT INTO appointments (patient_id, doctor_id, appointment_date, "
                    + "appointment_time, duration_minutes, reason, status) VALUES (?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement statement = connection.prepareStatement(
                    sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                bindSchedule(statement, appointment.getPatientId(), appointment.getDoctorId(),
                        appointment.getDate(), appointment.getTime(), appointment.getDurationMinutes(),
                        appointment.getReason());
                statement.setString(7, appointment.getStatus().getLabel());
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Appointment insert did not return an ID.");
                    return keys.getLong(1);
                }
            }
        });
    }

    @Override
    public Optional<Appointment> findById(long id) throws SQLException {
        String sql = "SELECT " + APPOINTMENT_COLUMNS + " FROM appointments WHERE appointment_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(map(result)) : Optional.empty();
            }
        }
    }

    @Override
    public List<AppointmentSummary> search(String query, AppointmentStatus status) throws SQLException {
        String normalized = query == null ? "" : query.trim();
        String pattern = "%" + normalized + "%";
        String sql = "SELECT a." + APPOINTMENT_COLUMNS.replace(", ", ", a.")
                + ", p.full_name AS patient_name, d.full_name AS doctor_name "
                + "FROM appointments a JOIN patients p ON p.patient_id = a.patient_id "
                + "JOIN doctors d ON d.doctor_id = a.doctor_id "
                + "WHERE (? = '' OR p.full_name LIKE ? OR d.full_name LIKE ? OR "
                + "CAST(a.appointment_id AS CHAR) LIKE ? OR "
                + "CAST(a.patient_id AS CHAR) LIKE ? OR "
                + "CAST(a.doctor_id AS CHAR) LIKE ? OR a.reason LIKE ?) "
                + "AND (? IS NULL OR a.status = ?) "
                + "ORDER BY a.appointment_date DESC, a.appointment_time DESC, a.appointment_id DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, normalized);
            for (int i = 2; i <= 7; i++) statement.setString(i, pattern);
            if (status == null) {
                statement.setNull(8, java.sql.Types.VARCHAR);
                statement.setNull(9, java.sql.Types.VARCHAR);
            } else {
                statement.setString(8, status.getLabel());
                statement.setString(9, status.getLabel());
            }
            try (ResultSet result = statement.executeQuery()) {
                List<AppointmentSummary> summaries = new ArrayList<>();
                while (result.next()) {
                    summaries.add(new AppointmentSummary(map(result),
                            result.getString("patient_name"), result.getString("doctor_name")));
                }
                return summaries;
            }
        }
    }

    @Override
    public boolean reschedule(long id, LocalDate date, LocalTime time, int durationMinutes)
            throws SQLException {
        return inTransaction(connection -> {
            long doctorId = findDoctorId(connection, id);
            if (doctorId <= 0) return false;
            lockAvailableDoctor(connection, doctorId);
            Appointment current = findById(connection, id);
            if (current == null) return false;
            if (current.getStatus() == AppointmentStatus.CANCELLED
                    || current.getStatus() == AppointmentStatus.COMPLETED) {
                throw new IllegalArgumentException("Only scheduled or pending appointments can be rescheduled.");
            }
            if (current.getDoctorId() != doctorId) {
                throw new SQLException("Appointment doctor changed while rescheduling.");
            }
            requirePatient(connection, current.getPatientId());
            requireNoConflict(connection, current.getPatientId(), current.getDoctorId(),
                    date, time, durationMinutes, id);
            String sql = "UPDATE appointments SET appointment_date = ?, appointment_time = ?, "
                    + "duration_minutes = ? WHERE appointment_id = ? "
                    + "AND status IN ('Scheduled', 'Pending')";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setDate(1, Date.valueOf(date));
                statement.setTime(2, Time.valueOf(time));
                statement.setInt(3, durationMinutes);
                statement.setLong(4, id);
                return statement.executeUpdate() > 0;
            }
        });
    }

    @Override
    public boolean updateStatus(long id, AppointmentStatus status) throws SQLException {
        String sql = "UPDATE appointments SET status = ? WHERE appointment_id = ? "
                + "AND status IN ('Scheduled', 'Pending')";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.getLabel());
            statement.setLong(2, id);
            return statement.executeUpdate() > 0;
        }
    }

    @Override
    public int countOn(LocalDate date) throws SQLException {
        String sql = "SELECT COUNT(*) FROM appointments WHERE appointment_date = ? "
                + "AND status <> 'Cancelled'";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, Date.valueOf(date));
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    private Appointment findById(Connection connection, long id) throws SQLException {
        String sql = "SELECT " + APPOINTMENT_COLUMNS + " FROM appointments "
                + "WHERE appointment_id = ? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? map(result) : null;
            }
        }
    }

    private long findDoctorId(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT doctor_id FROM appointments WHERE appointment_id = ?")) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getLong("doctor_id") : 0;
            }
        }
    }

    private void lockAvailableDoctor(Connection connection, long doctorId) throws SQLException {
        String sql = "SELECT available FROM doctors WHERE doctor_id = ? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, doctorId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new IllegalArgumentException("The selected doctor does not exist.");
                if (!result.getBoolean("available")) {
                    throw new IllegalArgumentException("The selected doctor is not available for appointments.");
                }
            }
        }
    }

    private void requirePatient(Connection connection, long patientId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT patient_id FROM patients WHERE patient_id = ? FOR UPDATE")) {
            statement.setLong(1, patientId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new IllegalArgumentException("The selected patient does not exist.");
            }
        }
    }

    private void requireNoConflict(Connection connection, long patientId, long doctorId, LocalDate date,
                                   LocalTime time, int durationMinutes, long excludeId)
            throws SQLException {
        String sql = "SELECT appointment_id, patient_id, doctor_id, appointment_time, duration_minutes "
                + "FROM appointments "
                + "WHERE (doctor_id = ? OR patient_id = ?) AND appointment_date = ? "
                + "AND status <> 'Cancelled' "
                + "AND appointment_id <> ? FOR UPDATE";
        LocalTime requestedEnd = time.plusMinutes(durationMinutes);
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, doctorId);
            statement.setLong(2, patientId);
            statement.setDate(3, Date.valueOf(date));
            statement.setLong(4, excludeId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    LocalTime existingStart = result.getTime("appointment_time").toLocalTime();
                    LocalTime existingEnd = existingStart.plusMinutes(result.getInt("duration_minutes"));
                    if (time.isBefore(existingEnd) && existingStart.isBefore(requestedEnd)) {
                        throw new IllegalArgumentException("The selected "
                                + (result.getLong("doctor_id") == doctorId ? "doctor" : "patient")
                                + " already has an appointment during that time.");
                    }
                }
            }
        }
    }

    private void bindSchedule(PreparedStatement statement, long patientId, long doctorId,
                              LocalDate date, LocalTime time, int durationMinutes, String reason)
            throws SQLException {
        statement.setLong(1, patientId);
        statement.setLong(2, doctorId);
        statement.setDate(3, Date.valueOf(date));
        statement.setTime(4, Time.valueOf(time));
        statement.setInt(5, durationMinutes);
        statement.setString(6, reason);
    }

    private Appointment map(ResultSet result) throws SQLException {
        Timestamp createdAt = result.getTimestamp("created_at");
        LocalDateTime created = createdAt == null ? null : createdAt.toLocalDateTime();
        return new Appointment(result.getLong("appointment_id"), result.getLong("patient_id"),
                result.getLong("doctor_id"), result.getDate("appointment_date").toLocalDate(),
                result.getTime("appointment_time").toLocalTime(), result.getInt("duration_minutes"),
                result.getString("reason"),
                AppointmentStatus.fromLabel(result.getString("status")), created);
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
