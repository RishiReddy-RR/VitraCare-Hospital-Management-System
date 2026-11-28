package com.hospital.hms.dao;

import com.hospital.hms.model.Bill;
import com.hospital.hms.model.BillSummary;
import com.hospital.hms.model.Payment;
import com.hospital.hms.model.PaymentStatus;
import com.hospital.hms.util.DatabaseConnection;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcBillingDAO implements BillingDAO {
    private static final String BILL_COLUMNS = "bill_id, patient_id, appointment_id, "
            + "consultation_charges, additional_charges, discount, tax, total_amount, "
            + "payment_status, bill_date";

    @Override
    public long insert(Bill bill) throws SQLException {
        return inTransaction(connection -> {
            requirePatient(connection, bill.getPatientId());
            if (bill.getAppointmentId() != null) {
                requireAppointmentBelongsToPatient(connection, bill.getAppointmentId(), bill.getPatientId());
            }
            String sql = "INSERT INTO bills (patient_id, appointment_id, consultation_charges, "
                    + "additional_charges, discount, tax, total_amount, payment_status) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, 'Pending')";
            try (PreparedStatement statement = connection.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setLong(1, bill.getPatientId());
                if (bill.getAppointmentId() == null) statement.setNull(2, java.sql.Types.BIGINT);
                else statement.setLong(2, bill.getAppointmentId());
                statement.setBigDecimal(3, bill.getConsultationCharges());
                statement.setBigDecimal(4, bill.getAdditionalCharges());
                statement.setBigDecimal(5, bill.getDiscount());
                statement.setBigDecimal(6, bill.getTax());
                statement.setBigDecimal(7, bill.getTotalAmount());
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Bill insert did not return an ID.");
                    return keys.getLong(1);
                }
            }
        });
    }

    @Override
    public Optional<Bill> findById(long id) throws SQLException {
        String sql = "SELECT " + BILL_COLUMNS + " FROM bills WHERE bill_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(mapBill(result)) : Optional.empty();
            }
        }
    }

    @Override
    public List<BillSummary> search(String query) throws SQLException {
        String normalized = query == null ? "" : query.trim();
        String pattern = "%" + normalized + "%";
        String sql = "SELECT b.bill_id, b.patient_id, b.appointment_id, b.consultation_charges, "
                + "b.additional_charges, b.discount, b.tax, b.total_amount, b.payment_status, b.bill_date "
                + ", p.full_name AS patient_name, COALESCE(SUM(pay.amount), 0.00) AS amount_paid "
                + "FROM bills b JOIN patients p ON p.patient_id = b.patient_id "
                + "LEFT JOIN payments pay ON pay.bill_id = b.bill_id "
                + "WHERE (? = '' OR CAST(b.bill_id AS CHAR) LIKE ? OR "
                + "CAST(b.patient_id AS CHAR) LIKE ? OR p.full_name LIKE ?) "
                + "GROUP BY b.bill_id, p.full_name "
                + "ORDER BY b.bill_date DESC, b.bill_id DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, normalized);
            statement.setString(2, pattern);
            statement.setString(3, pattern);
            statement.setString(4, pattern);
            try (ResultSet result = statement.executeQuery()) {
                List<BillSummary> bills = new ArrayList<>();
                while (result.next()) {
                    Bill bill = mapBill(result);
                    bills.add(new BillSummary(bill, result.getString("patient_name"),
                            result.getBigDecimal("amount_paid")));
                }
                return bills;
            }
        }
    }

    @Override
    public List<Payment> paymentsForBill(long billId) throws SQLException {
        String sql = "SELECT payment_id, bill_id, amount, payment_method, reference_number, paid_at "
                + "FROM payments WHERE bill_id = ? ORDER BY paid_at, payment_id";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, billId);
            try (ResultSet result = statement.executeQuery()) {
                List<Payment> payments = new ArrayList<>();
                while (result.next()) payments.add(mapPayment(result));
                return payments;
            }
        }
    }

    @Override
    public long recordPayment(long billId, BigDecimal amount, String method, String reference)
            throws SQLException {
        return inTransaction(connection -> {
            Bill bill = findBillForUpdate(connection, billId);
            if (bill == null) throw new IllegalArgumentException("The selected bill does not exist.");
            if (bill.getPaymentStatus() == PaymentStatus.CANCELLED) {
                throw new IllegalArgumentException("Cancelled bills cannot receive payments.");
            }
            BigDecimal paid = paidTotal(connection, billId);
            BigDecimal balance = bill.getTotalAmount().subtract(paid);
            if (amount.compareTo(balance) > 0) {
                throw new IllegalArgumentException("Payment exceeds the outstanding balance of " + balance + ".");
            }
            String sql = "INSERT INTO payments (bill_id, amount, payment_method, reference_number) "
                    + "VALUES (?, ?, ?, ?)";
            long paymentId;
            try (PreparedStatement statement = connection.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setLong(1, billId);
                statement.setBigDecimal(2, amount);
                statement.setString(3, method);
                statement.setString(4, reference);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Payment insert did not return an ID.");
                    paymentId = keys.getLong(1);
                }
            }
            BigDecimal newPaid = paid.add(amount);
            PaymentStatus status = newPaid.compareTo(bill.getTotalAmount()) >= 0
                    ? PaymentStatus.PAID : PaymentStatus.PARTIALLY_PAID;
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE bills SET payment_status = ? WHERE bill_id = ?")) {
                statement.setString(1, status.getLabel());
                statement.setLong(2, billId);
                statement.executeUpdate();
            }
            return paymentId;
        });
    }

    @Override
    public boolean cancel(long billId) throws SQLException {
        return inTransaction(connection -> {
            Bill bill = findBillForUpdate(connection, billId);
            if (bill == null) return false;
            if (paidTotal(connection, billId).signum() > 0) {
                throw new IllegalArgumentException("A bill with payments cannot be cancelled.");
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE bills SET payment_status = 'Cancelled' "
                            + "WHERE bill_id = ? AND payment_status = 'Pending'")) {
                statement.setLong(1, billId);
                return statement.executeUpdate() > 0;
            }
        });
    }

    @Override
    public int countPending() throws SQLException {
        String sql = "SELECT COUNT(*) FROM bills WHERE payment_status IN ('Pending', 'Partially Paid')";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getInt(1);
        }
    }

    private void requirePatient(Connection connection, long patientId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT patient_id FROM patients WHERE patient_id = ?")) {
            statement.setLong(1, patientId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new IllegalArgumentException("The selected patient does not exist.");
            }
        }
    }

    private void requireAppointmentBelongsToPatient(Connection connection, long appointmentId,
                                                    long patientId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT patient_id FROM appointments WHERE appointment_id = ?")) {
            statement.setLong(1, appointmentId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) throw new IllegalArgumentException("The selected appointment does not exist.");
                if (result.getLong("patient_id") != patientId) {
                    throw new IllegalArgumentException(
                            "The appointment must belong to the selected patient.");
                }
            }
        }
    }

    private Bill findBillForUpdate(Connection connection, long billId) throws SQLException {
        String sql = "SELECT " + BILL_COLUMNS + " FROM bills WHERE bill_id = ? FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, billId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapBill(result) : null;
            }
        }
    }

    private BigDecimal paidTotal(Connection connection, long billId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COALESCE(SUM(amount), 0.00) FROM payments WHERE bill_id = ?")) {
            statement.setLong(1, billId);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getBigDecimal(1);
            }
        }
    }

    private Bill mapBill(ResultSet result) throws SQLException {
        Timestamp timestamp = result.getTimestamp("bill_date");
        LocalDateTime billDate = timestamp == null ? null : timestamp.toLocalDateTime();
        long appointmentValue = result.getLong("appointment_id");
        Long appointmentId = result.wasNull() ? null : appointmentValue;
        return new Bill(result.getLong("bill_id"), result.getLong("patient_id"),
                appointmentId,
                result.getBigDecimal("consultation_charges"), result.getBigDecimal("additional_charges"),
                result.getBigDecimal("discount"), result.getBigDecimal("tax"),
                result.getBigDecimal("total_amount"),
                PaymentStatus.fromLabel(result.getString("payment_status")), billDate);
    }

    private Payment mapPayment(ResultSet result) throws SQLException {
        Timestamp timestamp = result.getTimestamp("paid_at");
        return new Payment(result.getLong("payment_id"), result.getLong("bill_id"),
                result.getBigDecimal("amount"), result.getString("payment_method"),
                result.getString("reference_number"),
                timestamp == null ? null : timestamp.toLocalDateTime());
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
