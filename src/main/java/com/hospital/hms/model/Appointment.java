package com.hospital.hms.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public final class Appointment {
    private final long id;
    private final long patientId;
    private final long doctorId;
    private final LocalDate date;
    private final LocalTime time;
    private final int durationMinutes;
    private final String reason;
    private final AppointmentStatus status;
    private final LocalDateTime createdAt;

    public Appointment(long id, long patientId, long doctorId, LocalDate date, LocalTime time,
                       int durationMinutes, String reason, AppointmentStatus status,
                       LocalDateTime createdAt) {
        this.id = id;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.date = date;
        this.time = time;
        this.durationMinutes = durationMinutes;
        this.reason = reason;
        this.status = status;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public long getPatientId() { return patientId; }
    public long getDoctorId() { return doctorId; }
    public LocalDate getDate() { return date; }
    public LocalTime getTime() { return time; }
    public int getDurationMinutes() { return durationMinutes; }
    public String getReason() { return reason; }
    public AppointmentStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
