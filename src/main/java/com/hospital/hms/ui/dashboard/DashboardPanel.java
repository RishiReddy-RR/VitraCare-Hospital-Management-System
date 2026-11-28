package com.hospital.hms.ui.dashboard;

import com.hospital.hms.model.Admin;
import com.hospital.hms.model.AppointmentStatus;
import com.hospital.hms.model.AppointmentSummary;
import com.hospital.hms.model.DashboardSnapshot;
import com.hospital.hms.config.AppConfig;
import com.hospital.hms.dao.RepositoryFactory;
import com.hospital.hms.util.AppPreferences;
import com.hospital.hms.service.DashboardService;
import com.hospital.hms.ui.IconFactory;
import com.hospital.hms.ui.components.ModernButton;
import com.hospital.hms.ui.components.RoundedPanel;
import com.hospital.hms.ui.components.ModernTable;
import com.hospital.hms.ui.theme.UITheme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.sql.SQLException;
import java.math.BigDecimal;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;

public final class DashboardPanel {
    private final Admin admin;
    private final Runnable registerPatient;
    private final Runnable addDoctor;
    private final Runnable bookAppointment;
    private final Runnable generateBill;
    private final Runnable createMedicalRecord;
    private final DashboardService dashboardService =
            new DashboardService(RepositoryFactory.dashboard());
    private final JLabel patientCount = new JLabel("—");
    private final JLabel doctorCount = new JLabel("—");
    private final JLabel todayCount = new JLabel("—");
    private final JLabel pendingBillCount = new JLabel("—");
    private final JLabel pendingAppointmentCount = new JLabel("—");
    private final JLabel completedAppointmentCount = new JLabel("—");
    private final JLabel totalRevenue = new JLabel("—");
    private final JLabel outstandingBalance = new JLabel("—");
    private final JComboBox<Integer> rangeFilter = new JComboBox<>(new Integer[]{7, 30, 90});
    private final JPanel analytics = new JPanel(new GridLayout(1, 3, 14, 0));
    private final BarChart activityChart = new BarChart(new int[7], UITheme.BLUE);
    private final BarChart registrationChart = new BarChart(new int[7], UITheme.SUCCESS);
    private final DonutChart statusChart = new DonutChart();
    private final JLabel activitySubtitle = new JLabel("Loading...");
    private final JLabel registrationSubtitle = new JLabel("Loading...");
    private final DefaultTableModel appointmentModel = new DefaultTableModel(
            new Object[]{"Appointment ID", "Patient Name", "Doctor Name", "Date", "Time", "Status"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JLabel dataMode = new JLabel(AppConfig.demoMode()
            ? "DEMO DATA · In-memory only" : "LIVE DATABASE");
    private boolean loading;
    private Integer pendingRange;
    private Consumer<DashboardSnapshot> snapshotListener = snapshot -> {};

    public DashboardPanel(Admin admin, Runnable registerPatient, Runnable addDoctor,
                          Runnable bookAppointment, Runnable generateBill) {
        this(admin, registerPatient, addDoctor, bookAppointment, generateBill, null);
    }

    public DashboardPanel(Admin admin, Runnable registerPatient, Runnable addDoctor,
                          Runnable bookAppointment, Runnable generateBill, Runnable createMedicalRecord) {
        this.admin = admin;
        this.registerPatient = registerPatient;
        this.addDoctor = addDoctor;
        this.bookAppointment = bookAppointment;
        this.generateBill = generateBill;
        this.createMedicalRecord = createMedicalRecord;
    }

    public JPanel createView() {
        JPanel root = new JPanel();
        root.setBackground(UITheme.CANVAS);
        root.setLayout(new GridBagLayout());
        root.setBorder(BorderFactory.createEmptyBorder(24, 28, 28, 28));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridy = 0;
        root.add(createWelcome(), c);

        c.gridy = 1;
        c.insets = new Insets(14, 0, 0, 0);
        root.add(createQuickActions(), c);

        c.gridy = 2;
        c.insets = new Insets(18, 0, 18, 0);
        root.add(createKpis(), c);

        c.gridy = 3;
        c.insets = new Insets(0, 0, 18, 0);
        root.add(createAnalytics(), c);

        c.gridy = 4;
        c.insets = new Insets(0, 0, 0, 0);
        root.add(createAppointments(), c);
        loadSnapshot((Integer) rangeFilter.getSelectedItem());
        return root;
    }

    private JPanel createQuickActions() {
        JPanel section = new JPanel(new BorderLayout(0, 8));
        section.setOpaque(false);
        JLabel heading = new JLabel("Quick actions");
        heading.setFont(UITheme.FONT_MEDIUM);
        heading.setForeground(UITheme.TEXT);
        JPanel actions = new JPanel(new GridLayout(1, createMedicalRecord == null ? 2 : 3, 10, 0));
        actions.setOpaque(false);
        ModernButton doctor = new ModernButton("Add Doctor", UITheme.BLUE, UITheme.BLUE_DARK, 9);
        doctor.addActionListener(e -> addDoctor.run());
        ModernButton bill = ModernButton.secondary("Generate Bill");
        bill.addActionListener(e -> generateBill.run());
        actions.add(doctor);
        if (createMedicalRecord != null) {
            ModernButton record = ModernButton.secondary("Create Medical Record");
            record.addActionListener(e -> createMedicalRecord.run());
            actions.add(record);
        }
        actions.add(bill);
        section.add(heading, BorderLayout.NORTH);
        section.add(actions, BorderLayout.CENTER);
        return section;
    }

    private JPanel createWelcome() {
        RoundedPanel banner = new RoundedPanel(16);
        banner.setBackground(UITheme.NAVY);
        banner.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));
        banner.setLayout(new BorderLayout());

        JPanel text = new JPanel(new BorderLayout(0, 5));
        text.setOpaque(false);
        JLabel hello = new JLabel("Good Morning, " + admin.getFullName().split(" ")[0] + "!");
        hello.setForeground(Color.WHITE);
        hello.setFont(new Font("Segoe UI", Font.BOLD, 24));
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy"));
        JLabel overview = new JLabel("<html><body>Here is today's hospital overview. "
                + "<span style='color:#a9b8d3'>" + date + "</span></body></html>");
        overview.setForeground(new Color(219, 228, 242));
        overview.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        text.add(hello, BorderLayout.NORTH);
        text.add(overview, BorderLayout.SOUTH);
        banner.add(text, BorderLayout.WEST);

        JPanel actions = new JPanel(new GridLayout(1, 2, 10, 0));
        actions.setOpaque(false);
        ModernButton patient = new ModernButton("Register Patient", UITheme.BLUE, UITheme.BLUE_DARK, 10);
        patient.addActionListener(e -> registerPatient.run());
        ModernButton appointment = new ModernButton("Book Appointment", UITheme.NAVY_2,
                new Color(37, 56, 90), 10);
        appointment.addActionListener(e -> bookAppointment.run());
        actions.add(patient);
        actions.add(appointment);
        banner.add(actions, BorderLayout.EAST);
        return banner;
    }

    private JPanel createKpis() {
        JPanel grid = new JPanel(new GridLayout(0, 4, 14, 14));
        grid.setOpaque(false);
        grid.add(kpi(patientCount, "Total Patients", "Current records", IconFactory.users(22, UITheme.BLUE),
                UITheme.BLUE_LIGHT));
        grid.add(kpi(doctorCount, "Total Doctors", "Current records", IconFactory.doctors(22, new Color(125, 91, 214)),
                new Color(245, 243, 255)));
        grid.add(kpi(todayCount, "Today's Appointments", "Not cancelled", IconFactory.calendar(22, UITheme.SUCCESS),
                UITheme.SUCCESS_LIGHT));
        grid.add(kpi(pendingBillCount, "Pending Bills", "Pending or partial", IconFactory.billing(22, UITheme.WARNING),
                UITheme.WARNING_LIGHT));
        grid.add(kpi(pendingAppointmentCount, "Pending Appointments", "Scheduled or pending",
                IconFactory.calendar(22, UITheme.BLUE), UITheme.BLUE_LIGHT));
        grid.add(kpi(completedAppointmentCount, "Completed Appointments", "All recorded",
                IconFactory.records(22, UITheme.SUCCESS), UITheme.SUCCESS_LIGHT));
        grid.add(kpi(totalRevenue, "Collected Revenue", "Recorded payments",
                IconFactory.billing(22, UITheme.SUCCESS), UITheme.SUCCESS_LIGHT));
        grid.add(kpi(outstandingBalance, "Outstanding Balance", "Across open bills",
                IconFactory.billing(22, UITheme.WARNING), UITheme.WARNING_LIGHT));
        return grid;
    }

    private JPanel kpi(JLabel valueLabel, String label, String detail, Icon icon, Color iconBackground) {
        RoundedPanel card = new RoundedPanel(14);
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createEmptyBorder(18, 18, 16, 18));
        card.setLayout(new BorderLayout(10, 8));

        JLabel iconLabel = new JLabel(icon);
        iconLabel.setOpaque(true);
        iconLabel.setBackground(iconBackground);
        iconLabel.setBorder(BorderFactory.createEmptyBorder(9, 9, 9, 9));
        iconLabel.setPreferredSize(new Dimension(44, 44));
        card.add(iconLabel, BorderLayout.WEST);

        JPanel copy = new JPanel(new BorderLayout());
        copy.setOpaque(false);
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 23));
        valueLabel.setForeground(UITheme.TEXT);
        JLabel nameLabel = new JLabel(label);
        nameLabel.setFont(UITheme.FONT_MEDIUM);
        nameLabel.setForeground(UITheme.MUTED);
        copy.add(valueLabel, BorderLayout.NORTH);
        copy.add(nameLabel, BorderLayout.CENTER);
        card.add(copy, BorderLayout.CENTER);

        JLabel detailLabel = new JLabel(detail);
        detailLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        detailLabel.setForeground(UITheme.MUTED);
        card.add(detailLabel, BorderLayout.SOUTH);
        return card;
    }

    private JPanel createAnalytics() {
        JPanel section = new JPanel(new BorderLayout(0, 10));
        section.setOpaque(false);
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JLabel label = new JLabel("Analytics");
        label.setFont(UITheme.FONT_MEDIUM);
        label.setForeground(UITheme.TEXT);
        JPanel controls = new JPanel(new GridBagLayout());
        controls.setOpaque(false);
        dataMode.setForeground(AppConfig.demoMode() ? UITheme.WARNING : UITheme.SUCCESS);
        dataMode.setFont(new Font("Segoe UI", Font.BOLD, 10));
        rangeFilter.setSelectedItem(AppPreferences.dashboardRangeDays());
        rangeFilter.setPreferredSize(new Dimension(125, 30));
        rangeFilter.setToolTipText("Choose dashboard chart date range");
        rangeFilter.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> list, Object value, int index, boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list,
                        value instanceof Integer days ? "Last " + days + " days" : value,
                        index, selected, focus);
            }
        });
        rangeFilter.addActionListener(e -> loadSnapshot((Integer) rangeFilter.getSelectedItem()));
        GridBagConstraints cc = new GridBagConstraints();
        cc.insets = new Insets(0, 0, 0, 10);
        controls.add(dataMode, cc);
        cc.insets = new Insets(0, 0, 0, 0);
        controls.add(rangeFilter, cc);
        heading.add(label, BorderLayout.WEST);
        heading.add(controls, BorderLayout.EAST);
        analytics.setOpaque(false);
        analytics.setPreferredSize(new Dimension(0, 210));
        analytics.add(chartCard("Appointment Activity", activitySubtitle, activityChart));
        analytics.add(chartCard("Patient Registrations", registrationSubtitle, registrationChart));
        analytics.add(statusCard());
        section.add(heading, BorderLayout.NORTH);
        section.add(analytics, BorderLayout.CENTER);
        return section;
    }

    private JPanel chartCard(String title, String subtitle, JPanel chart) {
        return chartCard(title, subtitleLabel(subtitle), chart);
    }

    private JPanel chartCard(String title, JLabel subtitle, JPanel chart) {
        RoundedPanel card = new RoundedPanel(14);
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createEmptyBorder(16, 16, 12, 16));
        card.setLayout(new BorderLayout());
        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setOpaque(false);
        JLabel heading = new JLabel(title);
        heading.setFont(UITheme.FONT_MEDIUM);
        heading.setForeground(UITheme.TEXT);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        subtitle.setForeground(UITheme.MUTED);
        titlePanel.add(heading, BorderLayout.NORTH);
        titlePanel.add(subtitle, BorderLayout.SOUTH);
        card.add(titlePanel, BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    private JLabel subtitleLabel(String subtitle) {
        return new JLabel(subtitle);
    }

    private JPanel cardTitle(String title, String subtitle) {
        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setOpaque(false);
        JLabel heading = new JLabel(title);
        heading.setFont(UITheme.FONT_MEDIUM);
        heading.setForeground(UITheme.TEXT);
        JLabel sub = new JLabel(subtitle);
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        sub.setForeground(UITheme.MUTED);
        titlePanel.add(heading, BorderLayout.NORTH);
        titlePanel.add(sub, BorderLayout.SOUTH);
        return titlePanel;
    }

    private JPanel statusCard() {
        RoundedPanel card = new RoundedPanel(14);
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createEmptyBorder(16, 16, 12, 16));
        card.setLayout(new BorderLayout());
        card.add(cardTitle("Appointment Status", "Selected date range"), BorderLayout.NORTH);

        JPanel legend = new JPanel(new GridBagLayout());
        legend.setOpaque(false);
        legend.add(statusChart, null);
        card.add(legend, BorderLayout.CENTER);
        return card;
    }

    private JPanel createAppointments() {
        RoundedPanel card = new RoundedPanel(14);
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        card.setLayout(new BorderLayout(0, 12));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Recent Appointments");
        title.setFont(UITheme.FONT_MEDIUM);
        title.setForeground(UITheme.TEXT);
        header.add(title, BorderLayout.WEST);
        JLabel hint = new JLabel("Sorted by date · Latest 50");
        hint.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        hint.setForeground(UITheme.MUTED);
        header.add(hint, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        JTable table = new ModernTable(appointmentModel);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private void loadSnapshot(int rangeDays) {
        if (rangeDays == 0) return;
        if (loading) {
            pendingRange = rangeDays;
            return;
        }
        loading = true;
        new SwingWorker<DashboardSnapshot, Void>() {
            @Override protected DashboardSnapshot doInBackground() throws SQLException {
                return dashboardService.load(rangeDays);
            }

            @Override protected void done() {
                loading = false;
                try {
                    updateSnapshot(get(), rangeDays);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showDashboardError("Loading dashboard data was interrupted.");
                } catch (ExecutionException e) {
                    showDashboardError(e.getCause() == null ? e.getMessage() : e.getCause().getMessage());
                }
                if (pendingRange != null) {
                    int nextRange = pendingRange;
                    pendingRange = null;
                    loadSnapshot(nextRange);
                }
            }
        }.execute();
    }

    public void refreshData() {
        int preferredRange = AppPreferences.dashboardRangeDays();
        if (!preferredRangeEquals(preferredRange)) {
            rangeFilter.setSelectedItem(preferredRange);
        } else {
            loadSnapshot(preferredRange);
        }
    }

    public void setSnapshotListener(Consumer<DashboardSnapshot> listener) {
        snapshotListener = listener == null ? snapshot -> {} : listener;
    }

    private boolean preferredRangeEquals(int days) {
        return Integer.valueOf(days).equals(rangeFilter.getSelectedItem());
    }

    private void updateSnapshot(DashboardSnapshot snapshot, int rangeDays) {
        snapshotListener.accept(snapshot);
        animateCount(patientCount, snapshot.getPatientCount());
        animateCount(doctorCount, snapshot.getDoctorCount());
        animateCount(todayCount, snapshot.getAppointmentsToday());
        animateCount(pendingBillCount, snapshot.getPendingBills());
        animateCount(pendingAppointmentCount, snapshot.getPendingAppointments());
        animateCount(completedAppointmentCount, snapshot.getCompletedAppointments());
        animateAmount(totalRevenue, snapshot.getTotalRevenue());
        animateAmount(outstandingBalance, snapshot.getOutstandingBalance());
        activityChart.setValues(snapshot.getAppointmentActivity());
        registrationChart.setValues(snapshot.getPatientRegistrations());
        statusChart.setCounts(snapshot.getAppointmentStatuses());
        String rangeText = "Last " + rangeDays + " days · 7 periods";
        activitySubtitle.setText(rangeText);
        registrationSubtitle.setText(rangeText);
        appointmentModel.setRowCount(0);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("MMM d, yyyy");
        DateTimeFormatter timeFormat = DateTimeFormatter.ofPattern("h:mm a");
        for (AppointmentSummary summary : snapshot.getRecentAppointments()) {
            appointmentModel.addRow(new Object[]{
                    "APT-" + summary.getAppointment().getId(),
                    summary.getPatientName(),
                    summary.getDoctorName(),
                    summary.getAppointment().getDate().format(dateFormat),
                    summary.getAppointment().getTime().format(timeFormat),
                    summary.getAppointment().getStatus().getLabel()
            });
        }
    }

    private void animateAmount(JLabel label, BigDecimal amount) {
        label.setText(amount.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString());
    }

    private void animateCount(JLabel label, int target) {
        int start;
        try {
            start = Integer.parseInt(label.getText());
        } catch (NumberFormatException e) {
            start = 0;
        }
        int initial = start;
        int[] frame = {0};
        Timer timer = new Timer(18, null);
        timer.addActionListener(e -> {
            frame[0]++;
            double progress = Math.min(1.0, frame[0] / 10.0);
            label.setText(Integer.toString((int) Math.round(initial + (target - initial) * progress)));
            if (progress >= 1.0) timer.stop();
        });
        timer.start();
    }

    private void showDashboardError(String message) {
        JOptionPane.showMessageDialog(null,
                message == null || message.isBlank() ? "Unable to load dashboard data." : message,
                "Dashboard Error", JOptionPane.ERROR_MESSAGE);
    }
}
