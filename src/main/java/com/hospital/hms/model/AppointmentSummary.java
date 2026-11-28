package com.hospital.hms.model;

public final class AppointmentSummary {
    private final Appointment appointment;
    private final String patientName;
    private final String doctorName;

    public AppointmentSummary(Appointment appointment, String patientName, String doctorName) {
        this.appointment = appointment;
        this.patientName = patientName;
        this.doctorName = doctorName;
    }

    public Appointment getAppointment() { return appointment; }
    public String getPatientName() { return patientName; }
    public String getDoctorName() { return doctorName; }
}
