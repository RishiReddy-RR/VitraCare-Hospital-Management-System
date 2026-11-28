package com.hospital.hms.dao;

import com.hospital.hms.model.Doctor;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface DoctorDAO {
    long insert(Doctor doctor) throws SQLException;
    Optional<Doctor> findById(long id) throws SQLException;
    List<Doctor> search(String query, String specialization) throws SQLException;
    boolean update(Doctor doctor) throws SQLException;
    boolean updateAvailability(long id, boolean available) throws SQLException;
    boolean delete(long id) throws SQLException;
    int count() throws SQLException;
}
