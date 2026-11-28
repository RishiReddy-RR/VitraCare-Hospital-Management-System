package com.hospital.hms.model;

import java.math.BigDecimal;

public final class BillSummary {
    private final Bill bill;
    private final String patientName;
    private final BigDecimal amountPaid;

    public BillSummary(Bill bill, String patientName, BigDecimal amountPaid) {
        this.bill = bill;
        this.patientName = patientName;
        this.amountPaid = amountPaid;
    }

    public Bill getBill() { return bill; }
    public String getPatientName() { return patientName; }
    public BigDecimal getAmountPaid() { return amountPaid; }
    public BigDecimal getBalance() { return bill.getTotalAmount().subtract(amountPaid); }
}
