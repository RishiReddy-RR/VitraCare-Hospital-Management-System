package com.hospital.hms.dao;

import com.hospital.hms.model.Appointment;
import com.hospital.hms.model.AppointmentStatus;
import com.hospital.hms.model.AppointmentSummary;
import com.hospital.hms.model.DashboardSnapshot;
import com.hospital.hms.util.DatabaseConnection;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class JdbcDashboardDAO implements DashboardDAO {
    @Override
    public DashboardSnapshot load(int rangeDays) throws SQLException {
        if (rangeDays != 7 && rangeDays != 30 && rangeDays != 90) {
            throw new IllegalArgumentException("Dashboard range must be 7, 30 or 90 days.");
        }
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(rangeDays - 1L);
        try (Connection connection = DatabaseConnection.getConnection()) {
            int patientCount = count(connection, "SELECT COUNT(*) FROM patients");
            int doctorCount = count(connection, "SELECT COUNT(*) FROM doctors");
            int appointmentsToday = count(connection,
                    "SELECT COUNT(*) FROM appointments WHERE appointment_date = ? AND status <> 'Cancelled'",
                    Date.valueOf(today));
            int pendingAppointments = count(connection,
                    "SELECT COUNT(*) FROM appointments WHERE status IN ('Scheduled', 'Pending')");
            int completedAppointments = count(connection,
                    "SELECT COUNT(*) FROM appointments WHERE status = 'Completed'");
            int pendingBills = count(connection,
                    "SELECT COUNT(*) FROM bills WHERE payment_status IN ('Pending', 'Partially Paid')");
            BigDecimal totalRevenue = amount(connection,
                    "SELECT COALESCE(SUM(amount), 0.00) FROM payments");
            BigDecimal outstandingBalance = amount(connection,
                    "SELECT COALESCE(SUM(b.total_amount - COALESCE(p.amount_paid, 0.00)), 0.00) "
                    + "FROM bills b LEFT JOIN (SELECT bill_id, SUM(amount) AS amount_paid "
                    + "FROM payments GROUP BY bill_id) p ON p.bill_id = b.bill_id "
                    + "WHERE b.payment_status IN ('Pending', 'Partially Paid')");
            int[] activity = buckets(connection, "appointments", "appointment_date", start, today,
                    rangeDays, "status <> 'Cancelled'");
            int[] registrations = buckets(connection, "patients", "DATE(created_at)", start, today,
                    rangeDays, "1 = 1");
            Map<AppointmentStatus, Integer> statuses = statuses(connection, start, today);
            List<AppointmentSummary> recent = recentAppointments(connection);
            return new DashboardSnapshot(patientCount, doctorCount, appointmentsToday,
                    pendingAppointments, completedAppointments, pendingBills, totalRevenue,
                    outstandingBalance, activity, registrations, statuses, recent);
        }
    }

    private BigDecimal amount(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            if (!result.next()) throw new SQLException("Dashboard amount query returned no result.");
            BigDecimal amount = result.getBigDecimal(1);
            return amount == null ? BigDecimal.ZERO : amount;
        }
    }

    private int count(Connection connection, String sql, Object... parameters) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) {
                if (parameters[i] instanceof Date date) statement.setDate(i + 1, date);
                else statement.setObject(i + 1, parameters[i]);
            }
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    private int[] buckets(Connection connection, String table, String dateColumn,
                          LocalDate start, LocalDate end, int rangeDays, String condition)
            throws SQLException {
        String sql = "SELECT " + dateColumn + " AS bucket_date, COUNT(*) FROM " + table
                + " WHERE " + dateColumn + " >= ? AND " + dateColumn + " <= ? AND "
                + condition + " GROUP BY bucket_date ORDER BY bucket_date";
        int[] values = new int[7];
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, Date.valueOf(start));
            statement.setDate(2, Date.valueOf(end));
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    LocalDate date = result.getDate("bucket_date").toLocalDate();
                    long dayOffset = ChronoUnit.DAYS.between(start, date);
                    int index = Math.min(6, (int) (dayOffset * 7 / rangeDays));
                    values[index] += result.getInt(2);
                }
            }
        }
        return values;
    }

    private Map<AppointmentStatus, Integer> statuses(Connection connection,
                                                      LocalDate start, LocalDate end)
            throws SQLException {
        Map<AppointmentStatus, Integer> counts = new EnumMap<>(AppointmentStatus.class);
        for (AppointmentStatus status : AppointmentStatus.values()) counts.put(status, 0);
        String sql = "SELECT status, COUNT(*) FROM appointments "
                + "WHERE appointment_date >= ? AND appointment_date <= ? GROUP BY status";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, Date.valueOf(start));
            statement.setDate(2, Date.valueOf(end));
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    counts.put(AppointmentStatus.fromLabel(result.getString(1)), result.getInt(2));
                }
            }
        }
        return counts;
    }

    private List<AppointmentSummary> recentAppointments(Connection connection) throws SQLException {
        String sql = "SELECT a.appointment_id, a.patient_id, a.doctor_id, a.appointment_date, "
                + "a.appointment_time, a.duration_minutes, a.reason, a.status, a.created_at, "
                + "p.full_name AS patient_name, d.full_name AS doctor_name "
                + "FROM appointments a JOIN patients p ON p.patient_id = a.patient_id "
                + "JOIN doctors d ON d.doctor_id = a.doctor_id "
                + "ORDER BY a.appointment_date DESC, a.appointment_time DESC, a.appointment_id DESC LIMIT 50";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<AppointmentSummary> rows = new ArrayList<>();
            while (result.next()) {
                Timestamp createdAt = result.getTimestamp("created_at");
                LocalDateTime created = createdAt == null ? null : createdAt.toLocalDateTime();
                Appointment appointment = new Appointment(result.getLong("appointment_id"),
                        result.getLong("patient_id"), result.getLong("doctor_id"),
                        result.getDate("appointment_date").toLocalDate(),
                        result.getTime("appointment_time").toLocalTime(),
                        result.getInt("duration_minutes"), result.getString("reason"),
                        AppointmentStatus.fromLabel(result.getString("status")), created);
                rows.add(new AppointmentSummary(appointment,
                        result.getString("patient_name"), result.getString("doctor_name")));
            }
            return rows;
        }
    }
}
