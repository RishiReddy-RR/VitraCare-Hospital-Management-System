package com.hospital.hms.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class Payment {
    private final long id;
    private final long billId;
    private final BigDecimal amount;
    private final String paymentMethod;
    private final String referenceNumber;
    private final LocalDateTime paidAt;

    public Payment(long id, long billId, BigDecimal amount, String paymentMethod,
                   String referenceNumber, LocalDateTime paidAt) {
        this.id = id;
        this.billId = billId;
        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.referenceNumber = referenceNumber;
        this.paidAt = paidAt;
    }

    public long getId() { return id; }
    public long getBillId() { return billId; }
    public BigDecimal getAmount() { return amount; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getReferenceNumber() { return referenceNumber; }
    public LocalDateTime getPaidAt() { return paidAt; }
}
