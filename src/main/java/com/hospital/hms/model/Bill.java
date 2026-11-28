package com.hospital.hms.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class Bill {
    private final long id;
    private final long patientId;
    private final Long appointmentId;
    private final BigDecimal consultationCharges;
    private final BigDecimal additionalCharges;
    private final BigDecimal discount;
    private final BigDecimal tax;
    private final BigDecimal totalAmount;
    private final PaymentStatus paymentStatus;
    private final LocalDateTime billDate;

    public Bill(long id, long patientId, Long appointmentId, BigDecimal consultationCharges,
                BigDecimal additionalCharges, BigDecimal discount, BigDecimal tax,
                BigDecimal totalAmount, PaymentStatus paymentStatus, LocalDateTime billDate) {
        this.id = id;
        this.patientId = patientId;
        this.appointmentId = appointmentId;
        this.consultationCharges = consultationCharges;
        this.additionalCharges = additionalCharges;
        this.discount = discount;
        this.tax = tax;
        this.totalAmount = totalAmount;
        this.paymentStatus = paymentStatus;
        this.billDate = billDate;
    }

    public long getId() { return id; }
    public long getPatientId() { return patientId; }
    public Long getAppointmentId() { return appointmentId; }
    public BigDecimal getConsultationCharges() { return consultationCharges; }
    public BigDecimal getAdditionalCharges() { return additionalCharges; }
    public BigDecimal getDiscount() { return discount; }
    public BigDecimal getTax() { return tax; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public LocalDateTime getBillDate() { return billDate; }
}
