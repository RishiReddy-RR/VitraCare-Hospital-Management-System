package com.hospital.hms.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class MedicalRecord {
    private final long id;
    private final long patientId;
    private final Long appointmentId;
    private final long doctorId;
    private final String diagnosis;
    private final String symptoms;
    private final String treatmentDetails;
    private final String prescription;
    private final String medicalNotes;
    private final LocalDate recordDate;
    private final LocalDate followUpDate;
    private final LocalDateTime createdAt;

    public MedicalRecord(long id, long patientId, Long appointmentId, long doctorId,
                         String diagnosis, String symptoms, String treatmentDetails,
                         String prescription, String medicalNotes, LocalDate recordDate,
                         LocalDate followUpDate, LocalDateTime createdAt) {
        this.id = id;
        this.patientId = patientId;
        this.appointmentId = appointmentId;
        this.doctorId = doctorId;
        this.diagnosis = diagnosis;
        this.symptoms = symptoms;
        this.treatmentDetails = treatmentDetails;
        this.prescription = prescription;
        this.medicalNotes = medicalNotes;
        this.recordDate = recordDate;
        this.followUpDate = followUpDate;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public long getPatientId() { return patientId; }
    public Long getAppointmentId() { return appointmentId; }
    public long getDoctorId() { return doctorId; }
    public String getDiagnosis() { return diagnosis; }
    public String getSymptoms() { return symptoms; }
    public String getTreatmentDetails() { return treatmentDetails; }
    public String getPrescription() { return prescription; }
    public String getMedicalNotes() { return medicalNotes; }
    public LocalDate getRecordDate() { return recordDate; }
    public LocalDate getFollowUpDate() { return followUpDate; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
