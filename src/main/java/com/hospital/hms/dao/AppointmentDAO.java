package com.hospital.hms.dao;

import com.hospital.hms.model.Appointment;
import com.hospital.hms.model.AppointmentStatus;
import com.hospital.hms.model.AppointmentSummary;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface AppointmentDAO {
    long book(Appointment appointment) throws SQLException;
    Optional<Appointment> findById(long id) throws SQLException;
    List<AppointmentSummary> search(String query, AppointmentStatus status) throws SQLException;
    boolean reschedule(long id, LocalDate date, LocalTime time, int durationMinutes) throws SQLException;
    boolean updateStatus(long id, AppointmentStatus status) throws SQLException;
    int countOn(LocalDate date) throws SQLException;
}
