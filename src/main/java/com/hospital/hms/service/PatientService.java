package com.hospital.hms.service;

import com.hospital.hms.dao.PatientDAO;
import com.hospital.hms.model.Patient;
import com.hospital.hms.util.ValidationUtils;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public final class PatientService {
    private final PatientDAO patientDAO;

    public PatientService(PatientDAO patientDAO) {
        this.patientDAO = patientDAO;
    }

    public Patient register(Patient patient) throws SQLException {
        Patient normalized = normalize(patient);
        long id = patientDAO.insert(normalized);
        return new Patient(id, normalized.getFullName(), normalized.getDateOfBirth(),
                normalized.getGender(), normalized.getPhone(), normalized.getEmail(),
                normalized.getAddress(), normalized.getBloodGroup(),
                normalized.getEmergencyContact(), LocalDateTime.now());
    }

    public Optional<Patient> findById(long id) throws SQLException {
        requireId(id);
        return patientDAO.findById(id);
    }

    public List<Patient> search(String query) throws SQLException {
        return patientDAO.search(query);
    }

    public boolean update(Patient patient) throws SQLException {
        if (patient == null) throw new IllegalArgumentException("Patient is required.");
        requireId(patient.getId());
        if (!patientDAO.update(normalize(patient))) {
            throw new SQLException("Patient no longer exists.", "02000");
        }
        return true;
    }

    public boolean delete(long id) throws SQLException {
        requireId(id);
        return patientDAO.delete(id);
    }

    public int count() throws SQLException {
        return patientDAO.count();
    }

    private Patient normalize(Patient patient) {
        if (patient == null) throw new IllegalArgumentException("Patient is required.");
        String fullName = ValidationUtils.required(patient.getFullName(), "Full name", 150);
        LocalDate dateOfBirth = patient.getDateOfBirth();
        if (dateOfBirth != null && dateOfBirth.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Date of birth cannot be in the future.");
        }
        return new Patient(patient.getId(), fullName, dateOfBirth,
                ValidationUtils.optional(patient.getGender(), "Gender", 30),
                ValidationUtils.phone(patient.getPhone()), ValidationUtils.email(patient.getEmail()),
                ValidationUtils.optional(patient.getAddress(), "Address", 500),
                ValidationUtils.optional(patient.getBloodGroup(), "Blood group", 10),
                ValidationUtils.optional(patient.getEmergencyContact(), "Emergency contact", 100),
                patient.getCreatedAt());
    }

    private void requireId(long id) {
        if (id <= 0) throw new IllegalArgumentException("A valid patient ID is required.");
    }
}
