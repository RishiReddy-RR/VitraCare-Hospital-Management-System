package com.hospital.hms.service;

import com.hospital.hms.dao.AppointmentDAO;
import com.hospital.hms.model.Appointment;
import com.hospital.hms.model.AppointmentStatus;
import com.hospital.hms.model.AppointmentSummary;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public final class AppointmentService {
    private final AppointmentDAO appointmentDAO;

    public AppointmentService(AppointmentDAO appointmentDAO) {
        this.appointmentDAO = appointmentDAO;
    }

    public long book(Appointment appointment) throws SQLException {
        validate(appointment);
        if (appointment.getId() != 0) throw new IllegalArgumentException("New appointments must not have an ID.");
        return appointmentDAO.book(appointment);
    }

    public Optional<Appointment> findById(long id) throws SQLException {
        requireId(id);
        return appointmentDAO.findById(id);
    }

    public List<AppointmentSummary> search(String query, AppointmentStatus status) throws SQLException {
        return appointmentDAO.search(query, status);
    }

    public boolean reschedule(long id, LocalDate date, LocalTime time, int durationMinutes)
            throws SQLException {
        requireId(id);
        validateSchedule(date, time, durationMinutes);
        return appointmentDAO.reschedule(id, date, time, durationMinutes);
    }

    public boolean updateStatus(long id, AppointmentStatus status) throws SQLException {
        requireId(id);
        if (status == null) throw new IllegalArgumentException("Appointment status is required.");
        return appointmentDAO.updateStatus(id, status);
    }

    public boolean cancel(long id) throws SQLException {
        return updateStatus(id, AppointmentStatus.CANCELLED);
    }

    public int countOn(LocalDate date) throws SQLException {
        if (date == null) throw new IllegalArgumentException("Appointment date is required.");
        return appointmentDAO.countOn(date);
    }

    private void validate(Appointment appointment) {
        if (appointment == null) throw new IllegalArgumentException("Appointment is required.");
        if (appointment.getPatientId() <= 0) throw new IllegalArgumentException("Select an existing patient.");
        if (appointment.getDoctorId() <= 0) throw new IllegalArgumentException("Select an existing doctor.");
        validateSchedule(appointment.getDate(), appointment.getTime(), appointment.getDurationMinutes());
        if (appointment.getReason() != null && appointment.getReason().length() > 1000) {
            throw new IllegalArgumentException("Reason must be no more than 1000 characters.");
        }
        if (appointment.getStatus() == null || appointment.getStatus() == AppointmentStatus.CANCELLED
                || appointment.getStatus() == AppointmentStatus.COMPLETED) {
            throw new IllegalArgumentException("A new appointment must be scheduled or pending.");
        }
    }

    private void validateSchedule(LocalDate date, LocalTime time, int durationMinutes) {
        if (date == null || time == null) throw new IllegalArgumentException("Appointment date and time are required.");
        if (date.isBefore(LocalDate.now())) throw new IllegalArgumentException("Appointment date cannot be in the past.");
        if (date.equals(LocalDate.now()) && !time.isAfter(LocalTime.now())) {
            throw new IllegalArgumentException("Appointment time must be in the future.");
        }
        if (durationMinutes < 10 || durationMinutes > 480) {
            throw new IllegalArgumentException("Appointment duration must be between 10 and 480 minutes.");
        }
        if (time.plusMinutes(durationMinutes).isBefore(time)) {
            throw new IllegalArgumentException("Appointment cannot extend beyond midnight.");
        }
    }

    private void requireId(long id) {
        if (id <= 0) throw new IllegalArgumentException("A valid appointment ID is required.");
    }
}
