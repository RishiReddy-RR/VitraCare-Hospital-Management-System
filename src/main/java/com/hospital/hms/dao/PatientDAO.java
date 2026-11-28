package com.hospital.hms.dao;

import com.hospital.hms.model.Patient;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface PatientDAO {
    long insert(Patient patient) throws SQLException;
    Optional<Patient> findById(long id) throws SQLException;
    List<Patient> search(String query) throws SQLException;
    boolean update(Patient patient) throws SQLException;
    boolean delete(long id) throws SQLException;
    int count() throws SQLException;
}
