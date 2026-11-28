package com.hospital.hms.ui.medicalrecord;

import com.hospital.hms.dao.RepositoryFactory;
import com.hospital.hms.navigation.Module;
import com.hospital.hms.service.DoctorService;
import com.hospital.hms.service.MedicalRecordService;
import com.hospital.hms.service.PatientService;
import javax.swing.JPanel;

public final class MedicalRecordModule implements Module {
    private final MedicalRecordPanel panel;

    public MedicalRecordModule() {
        panel = new MedicalRecordPanel(new MedicalRecordService(RepositoryFactory.medicalRecords()),
                new PatientService(RepositoryFactory.patients()),
                new DoctorService(RepositoryFactory.doctors()));
    }

    public MedicalRecordModule(MedicalRecordService records,
                               PatientService patients, DoctorService doctors) {
        panel = new MedicalRecordPanel(records, patients, doctors);
    }

    @Override public String id() { return "records"; }
    @Override public String title() { return "Medical Records"; }
    @Override public JPanel createView() { return panel.createView(); }
    public void openCreateForm() { panel.openCreateForm(); }
    public void searchFor(String query) { panel.searchFor(query); }
}
