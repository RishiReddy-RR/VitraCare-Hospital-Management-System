package com.hospital.hms.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class Doctor {
    private final long id;
    private final String fullName;
    private final String gender;
    private final String specialization;
    private final String qualification;
    private final int experienceYears;
    private final String phone;
    private final String email;
    private final BigDecimal consultationFee;
    private final boolean available;
    private final String department;
    private final LocalDateTime createdAt;

    public Doctor(long id, String fullName, String gender, String specialization,
                  String qualification, int experienceYears, String phone, String email,
                  BigDecimal consultationFee, boolean available, String department,
                  LocalDateTime createdAt) {
        this.id = id;
        this.fullName = fullName;
        this.gender = gender;
        this.specialization = specialization;
        this.qualification = qualification;
        this.experienceYears = experienceYears;
        this.phone = phone;
        this.email = email;
        this.consultationFee = consultationFee;
        this.available = available;
        this.department = department;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getGender() { return gender; }
    public String getSpecialization() { return specialization; }
    public String getQualification() { return qualification; }
    public int getExperienceYears() { return experienceYears; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public BigDecimal getConsultationFee() { return consultationFee; }
    public boolean isAvailable() { return available; }
    public String getDepartment() { return department; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
