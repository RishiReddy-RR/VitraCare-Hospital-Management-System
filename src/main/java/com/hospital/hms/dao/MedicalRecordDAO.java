package com.hospital.hms.dao;

import com.hospital.hms.model.MedicalRecord;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface MedicalRecordDAO {
    long insert(MedicalRecord record) throws SQLException;
    Optional<MedicalRecord> findById(long id) throws SQLException;
    List<MedicalRecord> search(String query) throws SQLException;
    List<MedicalRecord> historyForPatient(long patientId) throws SQLException;
    boolean update(MedicalRecord record) throws SQLException;
    boolean delete(long id) throws SQLException;
    int count() throws SQLException;
}
