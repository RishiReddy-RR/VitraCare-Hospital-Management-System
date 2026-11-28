package com.hospital.hms.model;

public enum AppointmentStatus {
    SCHEDULED("Scheduled"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
    PENDING("Pending");

    private final String label;

    AppointmentStatus(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }

    public static AppointmentStatus fromLabel(String label) {
        for (AppointmentStatus status : values()) {
            if (status.label.equalsIgnoreCase(label)) return status;
        }
        throw new IllegalArgumentException("Unknown appointment status: " + label);
    }
}
