package com.hospital.hms.service;

import com.hospital.hms.dao.MedicalRecordDAO;
import com.hospital.hms.model.MedicalRecord;
import com.hospital.hms.util.ValidationUtils;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public final class MedicalRecordService {
    private final MedicalRecordDAO medicalRecordDAO;

    public MedicalRecordService(MedicalRecordDAO medicalRecordDAO) {
        this.medicalRecordDAO = medicalRecordDAO;
    }

    public MedicalRecord create(MedicalRecord record) throws SQLException {
        MedicalRecord normalized = normalize(record);
        if (normalized.getId() != 0) {
            throw new IllegalArgumentException("New medical records must not have an ID.");
        }
        long id = medicalRecordDAO.insert(normalized);
        return new MedicalRecord(id, normalized.getPatientId(), normalized.getAppointmentId(),
                normalized.getDoctorId(), normalized.getDiagnosis(), normalized.getSymptoms(),
                normalized.getTreatmentDetails(), normalized.getPrescription(),
                normalized.getMedicalNotes(), normalized.getRecordDate(), normalized.getFollowUpDate(),
                LocalDateTime.now());
    }

    public Optional<MedicalRecord> findById(long id) throws SQLException {
        requireId(id);
        return medicalRecordDAO.findById(id);
    }

    public List<MedicalRecord> search(String query) throws SQLException {
        return medicalRecordDAO.search(query);
    }

    public List<MedicalRecord> historyForPatient(long patientId) throws SQLException {
        requireId(patientId);
        return medicalRecordDAO.historyForPatient(patientId);
    }

    public boolean update(MedicalRecord record) throws SQLException {
        if (record == null) throw new IllegalArgumentException("Medical record is required.");
        requireId(record.getId());
        if (!medicalRecordDAO.update(normalize(record))) {
            throw new SQLException("Medical record no longer exists.", "02000");
        }
        return true;
    }

    public boolean delete(long id) throws SQLException {
        requireId(id);
        return medicalRecordDAO.delete(id);
    }

    public int count() throws SQLException {
        return medicalRecordDAO.count();
    }

    private MedicalRecord normalize(MedicalRecord record) {
        if (record == null) throw new IllegalArgumentException("Medical record is required.");
        requireId(record.getPatientId());
        requireId(record.getDoctorId());
        if (record.getAppointmentId() != null) requireId(record.getAppointmentId());
        LocalDate date = record.getRecordDate();
        if (date == null) throw new IllegalArgumentException("Record date is required.");
        if (date.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Record date cannot be in the future.");
        }
        if (record.getFollowUpDate() != null && record.getFollowUpDate().isBefore(date)) {
            throw new IllegalArgumentException("Follow-up date cannot be before the record date.");
        }
        return new MedicalRecord(record.getId(), record.getPatientId(), record.getAppointmentId(),
                record.getDoctorId(),
                ValidationUtils.required(record.getDiagnosis(), "Diagnosis", 1000),
                ValidationUtils.optional(record.getSymptoms(), "Symptoms", 10000),
                ValidationUtils.optional(record.getTreatmentDetails(), "Treatment details", 10000),
                ValidationUtils.optional(record.getPrescription(), "Prescription", 10000),
                ValidationUtils.optional(record.getMedicalNotes(), "Medical notes", 10000),
                date, record.getFollowUpDate(), record.getCreatedAt());
    }

    private void requireId(long id) {
        if (id <= 0) throw new IllegalArgumentException("A valid record ID is required.");
    }
}
