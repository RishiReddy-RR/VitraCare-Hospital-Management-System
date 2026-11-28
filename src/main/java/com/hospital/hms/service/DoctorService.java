package com.hospital.hms.service;

import com.hospital.hms.dao.DoctorDAO;
import com.hospital.hms.model.Doctor;
import com.hospital.hms.util.ValidationUtils;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public final class DoctorService {
    private final DoctorDAO doctorDAO;

    public DoctorService(DoctorDAO doctorDAO) {
        this.doctorDAO = doctorDAO;
    }

    public Doctor register(Doctor doctor) throws SQLException {
        Doctor normalized = normalize(doctor);
        long id = doctorDAO.insert(normalized);
        return new Doctor(id, normalized.getFullName(), normalized.getGender(),
                normalized.getSpecialization(), normalized.getQualification(),
                normalized.getExperienceYears(), normalized.getPhone(), normalized.getEmail(),
                normalized.getConsultationFee(), normalized.isAvailable(),
                normalized.getDepartment(), LocalDateTime.now());
    }

    public Optional<Doctor> findById(long id) throws SQLException {
        requireId(id);
        return doctorDAO.findById(id);
    }

    public List<Doctor> search(String query, String specialization) throws SQLException {
        return doctorDAO.search(query, specialization);
    }

    public boolean update(Doctor doctor) throws SQLException {
        if (doctor == null) throw new IllegalArgumentException("Doctor is required.");
        requireId(doctor.getId());
        if (!doctorDAO.update(normalize(doctor))) {
            throw new SQLException("Doctor no longer exists.", "02000");
        }
        return true;
    }

    public boolean setAvailability(long id, boolean available) throws SQLException {
        requireId(id);
        return doctorDAO.updateAvailability(id, available);
    }

    public boolean delete(long id) throws SQLException {
        requireId(id);
        return doctorDAO.delete(id);
    }

    public int count() throws SQLException {
        return doctorDAO.count();
    }

    private Doctor normalize(Doctor doctor) {
        if (doctor == null) throw new IllegalArgumentException("Doctor is required.");
        int experience = doctor.getExperienceYears();
        if (experience < 0 || experience > 80) {
            throw new IllegalArgumentException("Experience must be between 0 and 80 years.");
        }
        BigDecimal fee = doctor.getConsultationFee();
        if (fee == null || fee.signum() < 0) {
            throw new IllegalArgumentException("Consultation fee cannot be negative.");
        }
        fee = fee.setScale(2, RoundingMode.HALF_UP);
        if (fee.precision() > 10) {
            throw new IllegalArgumentException("Consultation fee exceeds the supported amount.");
        }
        return new Doctor(doctor.getId(),
                ValidationUtils.required(doctor.getFullName(), "Full name", 150),
                ValidationUtils.optional(doctor.getGender(), "Gender", 30),
                ValidationUtils.required(doctor.getSpecialization(), "Specialization", 120),
                ValidationUtils.optional(doctor.getQualification(), "Qualification", 160),
                experience, ValidationUtils.phone(doctor.getPhone()),
                ValidationUtils.email(doctor.getEmail()), fee, doctor.isAvailable(),
                ValidationUtils.optional(doctor.getDepartment(), "Department", 120),
                doctor.getCreatedAt());
    }

    private void requireId(long id) {
        if (id <= 0) throw new IllegalArgumentException("A valid doctor ID is required.");
    }
}
