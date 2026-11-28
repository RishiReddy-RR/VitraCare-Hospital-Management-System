package com.hospital.hms.model;

public enum PaymentStatus {
    PAID("Paid"),
    PENDING("Pending"),
    PARTIALLY_PAID("Partially Paid"),
    CANCELLED("Cancelled");

    private final String label;

    PaymentStatus(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }

    public static PaymentStatus fromLabel(String label) {
        for (PaymentStatus status : values()) {
            if (status.label.equalsIgnoreCase(label)) return status;
        }
        throw new IllegalArgumentException("Unknown payment status: " + label);
    }
}
