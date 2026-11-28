package com.hospital.hms.ui.appointment;

import com.hospital.hms.dao.RepositoryFactory;
import com.hospital.hms.navigation.Module;
import com.hospital.hms.service.AppointmentService;
import com.hospital.hms.service.DoctorService;
import com.hospital.hms.service.PatientService;
import javax.swing.JPanel;

public final class AppointmentModule implements Module {
    private final AppointmentPanel panel;

    public AppointmentModule() {
        PatientService patients = new PatientService(RepositoryFactory.patients());
        DoctorService doctors = new DoctorService(RepositoryFactory.doctors());
        panel = new AppointmentPanel(new AppointmentService(RepositoryFactory.appointments()),
                patients, doctors);
    }

    public AppointmentModule(AppointmentService appointments,
                             PatientService patients, DoctorService doctors) {
        panel = new AppointmentPanel(appointments, patients, doctors);
    }

    @Override public String id() { return "appointments"; }
    @Override public String title() { return "Appointment Management"; }
    @Override public JPanel createView() { return panel.createView(); }
    public void openCreateForm() { panel.openCreateForm(); }
    public void searchFor(String query) { panel.searchFor(query); }
}
