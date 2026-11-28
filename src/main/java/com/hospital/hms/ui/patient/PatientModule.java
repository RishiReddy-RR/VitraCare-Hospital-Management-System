package com.hospital.hms.ui.patient;

import com.hospital.hms.dao.RepositoryFactory;
import com.hospital.hms.navigation.Module;
import com.hospital.hms.service.PatientService;
import com.hospital.hms.service.MedicalRecordService;
import com.hospital.hms.service.AppointmentService;
import com.hospital.hms.service.BillingService;
import javax.swing.JPanel;

public final class PatientModule implements Module {
    private final PatientPanel panel;

    public PatientModule() {
        this(new PatientService(RepositoryFactory.patients()),
                new MedicalRecordService(RepositoryFactory.medicalRecords()),
                new AppointmentService(RepositoryFactory.appointments()),
                new BillingService(RepositoryFactory.billing()));
    }

    public PatientModule(PatientService service) {
        this(service, null, null, null);
    }

    public PatientModule(PatientService service, MedicalRecordService records) {
        this(service, records, null, null);
    }

    public PatientModule(PatientService service, MedicalRecordService records,
                         AppointmentService appointments, BillingService billing) {
        panel = new PatientPanel(service, records, appointments, billing);
    }

    @Override public String id() { return "patients"; }
    @Override public String title() { return "Patient Management"; }
    @Override public JPanel createView() { return panel.createView(); }
    public void openCreateForm() { panel.openCreateForm(); }
    public void searchFor(String query) { panel.searchFor(query); }
}
