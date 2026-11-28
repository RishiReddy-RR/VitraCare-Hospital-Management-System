package com.hospital.hms.ui.doctor;

import com.hospital.hms.dao.RepositoryFactory;
import com.hospital.hms.navigation.Module;
import com.hospital.hms.service.DoctorService;
import com.hospital.hms.service.AppointmentService;
import javax.swing.JPanel;

public final class DoctorModule implements Module {
    private final DoctorPanel panel;

    public DoctorModule() {
        this(new DoctorService(RepositoryFactory.doctors()),
                new AppointmentService(RepositoryFactory.appointments()));
    }

    public DoctorModule(DoctorService service) {
        this(service, null);
    }

    public DoctorModule(DoctorService service, AppointmentService appointments) {
        panel = new DoctorPanel(service, appointments);
    }

    @Override public String id() { return "doctors"; }
    @Override public String title() { return "Doctor Management"; }
    @Override public JPanel createView() { return panel.createView(); }
    public void openCreateForm() { panel.openCreateForm(); }
    public void searchFor(String query) { panel.searchFor(query); }
}
