package com.hospital.hms.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class Patient {
    private final long id;
    private final String fullName;
    private final LocalDate dateOfBirth;
    private final String gender;
    private final String phone;
    private final String email;
    private final String address;
    private final String bloodGroup;
    private final String emergencyContact;
    private final LocalDateTime createdAt;

    public Patient(long id, String fullName, LocalDate dateOfBirth, String gender, String phone,
                   String email, String address, String bloodGroup, String emergencyContact,
                   LocalDateTime createdAt) {
        this.id = id;
        this.fullName = fullName;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.phone = phone;
        this.email = email;
        this.address = address;
        this.bloodGroup = bloodGroup;
        this.emergencyContact = emergencyContact;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public String getFullName() { return fullName; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public String getGender() { return gender; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public String getAddress() { return address; }
    public String getBloodGroup() { return bloodGroup; }
    public String getEmergencyContact() { return emergencyContact; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
