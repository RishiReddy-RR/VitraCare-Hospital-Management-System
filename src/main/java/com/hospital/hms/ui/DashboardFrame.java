package com.hospital.hms.ui;

import com.hospital.hms.model.Admin;
import com.hospital.hms.model.AppointmentStatus;
import com.hospital.hms.model.AppointmentSummary;
import com.hospital.hms.model.BillSummary;
import com.hospital.hms.model.Doctor;
import com.hospital.hms.model.DashboardSnapshot;
import com.hospital.hms.model.MedicalRecord;
import com.hospital.hms.model.Patient;
import com.hospital.hms.dao.RepositoryFactory;
import com.hospital.hms.navigation.Module;
import com.hospital.hms.navigation.NavigationController;
import com.hospital.hms.service.AppointmentService;
import com.hospital.hms.service.BillingService;
import com.hospital.hms.service.DoctorService;
import com.hospital.hms.service.MedicalRecordService;
import com.hospital.hms.service.PatientService;
import com.hospital.hms.service.DashboardService;
import com.hospital.hms.util.AppPreferences;
import com.hospital.hms.ui.dashboard.DashboardPanel;
import com.hospital.hms.ui.patient.PatientModule;
import com.hospital.hms.ui.doctor.DoctorModule;
import com.hospital.hms.ui.appointment.AppointmentModule;
import com.hospital.hms.ui.medicalrecord.MedicalRecordModule;
import com.hospital.hms.ui.billing.BillingModule;
import com.hospital.hms.ui.settings.SettingsModule;
import com.hospital.hms.ui.theme.UITheme;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.SwingUtilities;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingWorker;

public final class DashboardFrame extends JFrame {
    private final Admin admin;
    private final CardLayout contentLayout = new CardLayout();
    private final JPanel content = new JPanel(contentLayout);
    private final TopBarPanel topBar;
    private final SidebarPanel sidebar;
    private final NavigationController navigationController;
    private DashboardPanel dashboardPanel;
    private PatientModule patientModule;
    private DoctorModule doctorModule;
    private AppointmentModule appointmentModule;
    private MedicalRecordModule medicalRecordModule;
    private BillingModule billingModule;

    public DashboardFrame(Admin admin) {
        super("VitraCare - Administration");
        this.admin = admin;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 620));
        setSize(1450, 900);
        setLocationRelativeTo(null);

        navigationController = new NavigationController(this::showModule);
        sidebar = new SidebarPanel(navigationController, this::confirmLogout);
        topBar = new TopBarPanel(admin, sidebar::toggleCollapsed, this::globalSearch,
                navigationController::navigate, this::refreshNotifications, this::confirmLogout);

        setLayout(new BorderLayout());
        add(sidebar, BorderLayout.WEST);
        add(topBar, BorderLayout.NORTH);

        content.setBackground(UITheme.CANVAS);
        registerModules();
        add(content, BorderLayout.CENTER);
    }

    private void registerModules() {
        patientModule = new PatientModule();
        doctorModule = new DoctorModule();
        appointmentModule = new AppointmentModule();
        medicalRecordModule = new MedicalRecordModule();
        billingModule = new BillingModule();
        dashboardPanel = new DashboardPanel(
                admin,
                () -> openForm("patients", patientModule::openCreateForm),
                () -> openForm("doctors", doctorModule::openCreateForm),
                () -> openForm("appointments", appointmentModule::openCreateForm),
                () -> openForm("billing", billingModule::openCreateForm),
                () -> openForm("records", medicalRecordModule::openCreateForm));
        dashboardPanel.setSnapshotListener(snapshot -> topBar.setNotifications(noticesFor(snapshot)));
        navigationController.register(new Module() {
            @Override public String id() { return "dashboard"; }
            @Override public String title() { return "Dashboard"; }
            @Override public JPanel createView() {
                JScrollPane scroll = new JScrollPane(dashboardPanel.createView());
                scroll.setBorder(null);
                scroll.getVerticalScrollBar().setUnitIncrement(16);
                JPanel wrapper = new JPanel(new BorderLayout());
                wrapper.add(scroll);
                return wrapper;
            }
        });
        navigationController.register(patientModule);
        navigationController.register(doctorModule);
        navigationController.register(appointmentModule);
        navigationController.register(medicalRecordModule);
        navigationController.register(billingModule);
        navigationController.register(new SettingsModule(admin));

        for (String id : new String[]{"dashboard", "patients", "doctors", "appointments",
                "records", "billing", "settings"}) {
            Module module = navigationController.get(id);
            content.add(module.createView(), id);
        }
        navigationController.navigate("dashboard");
    }

    private void openForm(String moduleId, Runnable formAction) {
        navigationController.navigate(moduleId);
        SwingUtilities.invokeLater(formAction);
    }

    private void showModule(String id) {
        Module module = navigationController.get(id);
        if (module == null) return;
        contentLayout.show(content, id);
        if ("dashboard".equals(id) && dashboardPanel != null) dashboardPanel.refreshData();
        topBar.setTitle(module.title());
        sidebar.setActive(id);
    }

    private List<TopBarPanel.Notice> noticesFor(DashboardSnapshot snapshot) {
        List<TopBarPanel.Notice> notices = new ArrayList<>();
        if (snapshot.getPendingAppointments() > 0) {
            notices.add(new TopBarPanel.Notice(snapshot.getPendingAppointments()
                    + " scheduled appointment(s) need attention", "appointments"));
        }
        if (snapshot.getPendingBills() > 0) {
            notices.add(new TopBarPanel.Notice(snapshot.getPendingBills()
                    + " bill(s) have an outstanding balance", "billing"));
        }
        snapshot.getRecentAppointments().stream()
                .filter(summary -> !summary.getAppointment().getDate().isBefore(LocalDate.now()))
                .filter(summary -> summary.getAppointment().getStatus() == AppointmentStatus.SCHEDULED
                        || summary.getAppointment().getStatus() == AppointmentStatus.PENDING)
                .sorted(Comparator.comparing((AppointmentSummary summary) ->
                                summary.getAppointment().getDate())
                        .thenComparing(summary -> summary.getAppointment().getTime()))
                .limit(3)
                .forEach(summary -> notices.add(new TopBarPanel.Notice(
                        "Upcoming: " + summary.getPatientName() + " on "
                                + summary.getAppointment().getDate(), "appointments")));
        return notices;
    }

    private void globalSearch(String query) {
        new SwingWorker<List<SearchResult>, Void>() {
            @Override
            protected List<SearchResult> doInBackground() throws SQLException {
                List<SearchResult> results = new ArrayList<>();
                for (Patient patient : new PatientService(RepositoryFactory.patients())
                        .search(query).stream().limit(5).toList()) {
                    results.add(new SearchResult("patients", Long.toString(patient.getId()),
                            "Patient · " + patient.getFullName() + " · #" + patient.getId()));
                }
                for (Doctor doctor : new DoctorService(RepositoryFactory.doctors())
                        .search(query, "").stream().limit(5).toList()) {
                    results.add(new SearchResult("doctors", Long.toString(doctor.getId()),
                            "Doctor · " + doctor.getFullName() + " · #" + doctor.getId()));
                }
                for (AppointmentSummary appointment : new AppointmentService(RepositoryFactory.appointments())
                        .search(query, null).stream().limit(5).toList()) {
                    results.add(new SearchResult("appointments",
                            Long.toString(appointment.getAppointment().getId()),
                            "Appointment · " + appointment.getPatientName() + " · #"
                                    + appointment.getAppointment().getId()));
                }
                for (MedicalRecord record : new MedicalRecordService(RepositoryFactory.medicalRecords())
                        .search(query).stream().limit(5).toList()) {
                    results.add(new SearchResult("records", Long.toString(record.getId()),
                            "Medical record · " + record.getDiagnosis() + " · #" + record.getId()));
                }
                for (BillSummary bill : new BillingService(RepositoryFactory.billing())
                        .search(query).stream().limit(5).toList()) {
                    results.add(new SearchResult("billing", Long.toString(bill.getBill().getId()),
                            "Bill · " + bill.getPatientName() + " · #" + bill.getBill().getId()));
                }
                return results;
            }

            @Override
            protected void done() {
                try {
                    List<SearchResult> results = get();
                    if (results.isEmpty()) {
                        JOptionPane.showMessageDialog(DashboardFrame.this,
                                "No matching records were found.", "Global Search",
                                JOptionPane.INFORMATION_MESSAGE);
                        return;
                    }
                    Object selected = JOptionPane.showInputDialog(DashboardFrame.this,
                            "Select a result to open its module:",
                            "Global Search", JOptionPane.PLAIN_MESSAGE, null,
                            results.toArray(), results.get(0));
                    if (selected instanceof SearchResult result) openSearchResult(result);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    JOptionPane.showMessageDialog(DashboardFrame.this,
                            "Global search was interrupted.", "Global Search", JOptionPane.ERROR_MESSAGE);
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    JOptionPane.showMessageDialog(DashboardFrame.this,
                            "Global search failed: " + (cause == null ? e.getMessage() : cause.getMessage()),
                            "Global Search", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void refreshNotifications() {
        new SwingWorker<DashboardSnapshot, Void>() {
            @Override
            protected DashboardSnapshot doInBackground() throws SQLException {
                return new DashboardService(RepositoryFactory.dashboard())
                        .load(AppPreferences.dashboardRangeDays());
            }

            @Override
            protected void done() {
                try {
                    topBar.setNotifications(noticesFor(get()));
                    topBar.showNotifications();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    JOptionPane.showMessageDialog(DashboardFrame.this,
                            "Loading notifications was interrupted.",
                            "Notifications", JOptionPane.ERROR_MESSAGE);
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    JOptionPane.showMessageDialog(DashboardFrame.this,
                            "Loading notifications failed: "
                                    + (cause == null ? e.getMessage() : cause.getMessage()),
                            "Notifications", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void openSearchResult(SearchResult result) {
        navigationController.navigate(result.moduleId());
        switch (result.moduleId()) {
            case "patients" -> patientModule.searchFor(result.id());
            case "doctors" -> doctorModule.searchFor(result.id());
            case "appointments" -> appointmentModule.searchFor(result.id());
            case "records" -> medicalRecordModule.searchFor(result.id());
            case "billing" -> billingModule.searchFor(result.id());
            default -> throw new IllegalArgumentException("Unknown search result module.");
        }
    }

    private void confirmLogout() {
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to log out?",
                "Confirm Logout",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            dispose();
            new LoginFrame().setVisible(true);
        }
    }

    private record SearchResult(String moduleId, String id, String label) {
        @Override public String toString() { return label; }
    }
}
