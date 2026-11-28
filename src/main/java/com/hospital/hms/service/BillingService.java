package com.hospital.hms.service;

import com.hospital.hms.dao.BillingDAO;
import com.hospital.hms.model.Bill;
import com.hospital.hms.model.BillSummary;
import com.hospital.hms.model.Payment;
import com.hospital.hms.model.PaymentStatus;
import com.hospital.hms.util.ValidationUtils;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public final class BillingService {
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("99999999.99");
    private final BillingDAO billingDAO;

    public BillingService(BillingDAO billingDAO) {
        this.billingDAO = billingDAO;
    }

    public Bill createBill(long patientId, Long appointmentId, BigDecimal consultation,
                           BigDecimal additional, BigDecimal discount, BigDecimal tax)
            throws SQLException {
        requireId(patientId, "patient");
        if (appointmentId != null) requireId(appointmentId, "appointment");
        BigDecimal consultationAmount = money(consultation, "Consultation charges");
        BigDecimal additionalAmount = money(additional, "Additional charges");
        BigDecimal discountAmount = money(discount, "Discount");
        BigDecimal taxAmount = money(tax, "Tax");
        BigDecimal total = consultationAmount.add(additionalAmount).add(taxAmount)
                .subtract(discountAmount).setScale(2, RoundingMode.HALF_UP);
        if (total.signum() < 0) throw new IllegalArgumentException("Discount cannot exceed charges and tax.");
        if (total.signum() == 0) throw new IllegalArgumentException("Bill total must be greater than zero.");
        if (total.compareTo(MAX_AMOUNT) > 0) {
            throw new IllegalArgumentException("Bill total exceeds the supported amount of 99999999.99.");
        }

        Bill draft = new Bill(0, patientId, appointmentId, consultationAmount, additionalAmount,
                discountAmount, taxAmount, total, PaymentStatus.PENDING, LocalDateTime.now());
        long id = billingDAO.insert(draft);
        return new Bill(id, patientId, appointmentId, consultationAmount, additionalAmount,
                discountAmount, taxAmount, total, PaymentStatus.PENDING, LocalDateTime.now());
    }

    public Optional<Bill> findById(long id) throws SQLException {
        requireId(id, "bill");
        return billingDAO.findById(id);
    }

    public List<BillSummary> search(String query) throws SQLException {
        return billingDAO.search(query);
    }

    public List<Payment> paymentsForBill(long billId) throws SQLException {
        requireId(billId, "bill");
        return billingDAO.paymentsForBill(billId);
    }

    public Payment recordPayment(long billId, BigDecimal amount, String method, String reference)
            throws SQLException {
        requireId(billId, "bill");
        BigDecimal paymentAmount = money(amount, "Payment amount");
        if (paymentAmount.signum() == 0) throw new IllegalArgumentException("Payment amount must be greater than zero.");
        String normalizedMethod = ValidationUtils.required(method, "Payment method", 50);
        String normalizedReference = ValidationUtils.optional(reference, "Reference number", 120);
        long id = billingDAO.recordPayment(billId, paymentAmount, normalizedMethod, normalizedReference);
        return new Payment(id, billId, paymentAmount, normalizedMethod, normalizedReference, LocalDateTime.now());
    }

    public boolean cancel(long billId) throws SQLException {
        requireId(billId, "bill");
        return billingDAO.cancel(billId);
    }

    public int countPending() throws SQLException {
        return billingDAO.countPending();
    }

    private BigDecimal money(BigDecimal value, String field) {
        if (value == null) return ZERO;
        if (value.signum() < 0) throw new IllegalArgumentException(field + " cannot be negative.");
        BigDecimal normalized = value.setScale(2, RoundingMode.HALF_UP);
        if (normalized.precision() > 10) {
            throw new IllegalArgumentException(field + " exceeds the supported amount.");
        }
        return normalized;
    }

    private void requireId(long id, String type) {
        if (id <= 0) throw new IllegalArgumentException("A valid " + type + " ID is required.");
    }
}
