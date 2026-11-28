package com.hospital.hms.ui.billing;

import com.hospital.hms.dao.RepositoryFactory;
import com.hospital.hms.navigation.Module;
import com.hospital.hms.service.BillingService;
import com.hospital.hms.service.PatientService;
import javax.swing.JPanel;

public final class BillingModule implements Module {
    private final BillingPanel panel;

    public BillingModule() {
        panel = new BillingPanel(new BillingService(RepositoryFactory.billing()),
                new PatientService(RepositoryFactory.patients()));
    }

    public BillingModule(BillingService billingService, PatientService patientService) {
        panel = new BillingPanel(billingService, patientService);
    }

    @Override public String id() { return "billing"; }
    @Override public String title() { return "Billing & Payments"; }
    @Override public JPanel createView() { return panel.createView(); }
    public void openCreateForm() { panel.openCreateForm(); }
    public void searchFor(String query) { panel.searchFor(query); }
}
