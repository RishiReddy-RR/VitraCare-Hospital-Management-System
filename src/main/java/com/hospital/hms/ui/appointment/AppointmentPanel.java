package com.hospital.hms.ui.appointment;

import com.hospital.hms.model.Appointment;
import com.hospital.hms.model.AppointmentStatus;
import com.hospital.hms.model.AppointmentSummary;
import com.hospital.hms.model.Doctor;
import com.hospital.hms.model.Patient;
import com.hospital.hms.service.AppointmentService;
import com.hospital.hms.service.DoctorService;
import com.hospital.hms.service.PatientService;
import com.hospital.hms.ui.IconFactory;
import com.hospital.hms.ui.components.ModernButton;
import com.hospital.hms.ui.components.RoundedPanel;
import com.hospital.hms.ui.components.DataModeBadge;
import com.hospital.hms.ui.components.ModernTable;
import com.hospital.hms.ui.components.ModernTextField;
import com.hospital.hms.ui.components.SearchField;
import com.hospital.hms.ui.theme.UITheme;
import com.hospital.hms.util.DateInput;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.JTable;
import javax.swing.table.TableRowSorter;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.RowSorterEvent;
import javax.swing.table.DefaultTableModel;

public final class AppointmentPanel {
    private final AppointmentService appointmentService;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Patient", "Doctor", "Date", "Time", "Duration", "Status"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new ModernTable(tableModel);
    private final JTextField searchField = new SearchField("Search appointments");
    private final JComboBox<Object> statusFilter = new JComboBox<>();
    private final JComboBox<String> calendarView = new JComboBox<>(
            new String[]{"All appointments", "Day", "Week", "Month"});
    private final JTextField calendarDate = new ModernTextField(LocalDate.now().toString(), 10);
    private final JLabel countLabel = new JLabel("Loading appointments...");
    private final JLabel pageLabel = new JLabel();
    private final JButton previousPage = new JButton("Previous");
    private final JButton nextPage = new JButton("Next");
    private final Timer searchTimer;
    private List<AppointmentSummary> filteredAppointments = new ArrayList<>();
    private List<AppointmentSummary> appointments = new ArrayList<>();
    private int currentPage;
    private static final int PAGE_SIZE = 15;
    private boolean loading;
    private boolean reloadRequested;

    public AppointmentPanel(AppointmentService appointmentService,
                            PatientService patientService, DoctorService doctorService) {
        this.appointmentService = appointmentService;
        this.patientService = patientService;
        this.doctorService = doctorService;
        TableRowSorter<?> sorter = (TableRowSorter<?>) table.getRowSorter();
        sorter.setComparator(1, Comparator.comparing(Object::toString, String.CASE_INSENSITIVE_ORDER));
        sorter.setComparator(2, Comparator.comparing(Object::toString, String.CASE_INSENSITIVE_ORDER));
        sorter.setComparator(5, Comparator.comparingInt(
                value -> Integer.parseInt(value.toString().replace(" min", ""))));
        sorter.setComparator(6, Comparator.comparing(Object::toString, String.CASE_INSENSITIVE_ORDER));
        table.getRowSorter().addRowSorterListener(event -> {
            if (event.getType() == RowSorterEvent.Type.SORT_ORDER_CHANGED) {
                appointments = sortAppointments(
                        filteredAppointments, table.getRowSorter().getSortKeys());
                currentPage = 0;
                renderPage();
            }
        });
        searchTimer = new Timer(250, e -> refresh());
        searchTimer.setRepeats(false);
    }

    public JPanel createView() {
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(UITheme.CANVAS);
        root.setBorder(BorderFactory.createEmptyBorder(24, 28, 28, 28));
        root.add(createHeader(), BorderLayout.NORTH);
        root.add(createTableCard(), BorderLayout.CENTER);
        refresh();
        return root;
    }

    public void openCreateForm() {
        openBookingDialog(null);
    }

    public void searchFor(String query) {
        searchField.setText(query);
        searchTimer.stop();
        if (calendarView.getSelectedIndex() != 0) calendarView.setSelectedIndex(0);
        else refresh();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 12));
        header.setOpaque(false);
        JPanel titleBlock = new JPanel(new BorderLayout(0, 4));
        titleBlock.setOpaque(false);
        JLabel title = new JLabel("Appointments");
        title.setFont(UITheme.FONT_TITLE);
        title.setForeground(UITheme.TEXT);
        JLabel description = new JLabel("Book, reschedule and track patient appointments.");
        description.setFont(UITheme.FONT_REGULAR);
        description.setForeground(UITheme.MUTED);
        JPanel descriptionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        descriptionRow.setOpaque(false);
        descriptionRow.add(description);
        descriptionRow.add(DataModeBadge.create());
        titleBlock.add(title, BorderLayout.NORTH);
        titleBlock.add(descriptionRow, BorderLayout.SOUTH);
        header.add(titleBlock, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        searchField.setPreferredSize(new Dimension(200, 38));
        searchField.setToolTipText("Search by appointment ID, patient or doctor");
        searchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { scheduleSearch(); }
            @Override public void removeUpdate(DocumentEvent e) { scheduleSearch(); }
            @Override public void changedUpdate(DocumentEvent e) { scheduleSearch(); }
        });
        statusFilter.addItem("All statuses");
        for (AppointmentStatus status : AppointmentStatus.values()) statusFilter.addItem(status);
        statusFilter.setRenderer(new DefaultListCellRenderer() {
            @Override public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> list, Object value, int index, boolean selected, boolean focus) {
                Object label = value instanceof AppointmentStatus status
                        ? status.getLabel() : value;
                return super.getListCellRendererComponent(list, label, index, selected, focus);
            }
        });
        statusFilter.addActionListener(e -> scheduleSearch());
        statusFilter.setPreferredSize(new Dimension(150, 34));
        ModernButton add = new ModernButton("Book Appointment", UITheme.BLUE, UITheme.BLUE_DARK, 10);
        add.setIcon(IconFactory.plus(16, Color.WHITE));
        add.addActionListener(e -> openBookingDialog(null));
        actions.add(searchField);
        actions.add(add);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel createTableCard() {
        RoundedPanel card = new RoundedPanel(14);
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        card.setLayout(new BorderLayout(0, 12));
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JLabel title = new JLabel("Appointment Schedule");
        title.setFont(UITheme.FONT_MEDIUM);
        title.setForeground(UITheme.TEXT);
        countLabel.setFont(UITheme.FONT_REGULAR);
        countLabel.setForeground(UITheme.MUTED);
        JPanel headingText = new JPanel(new BorderLayout(0, 3));
        headingText.setOpaque(false);
        headingText.add(title, BorderLayout.NORTH);
        headingText.add(countLabel, BorderLayout.SOUTH);
        JPanel calendarControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        calendarControls.setOpaque(false);
        calendarView.setToolTipText("Show all appointments or an agenda for a selected period");
        calendarDate.setToolTipText("Anchor date for Day, Week or Month view (YYYY-MM-DD)");
        calendarDate.addActionListener(e -> refresh());
        calendarView.addActionListener(e -> refresh());
        calendarView.setPreferredSize(new Dimension(150, 34));
        calendarDate.setPreferredSize(new Dimension(120, 34));
        calendarControls.add(statusFilter);
        calendarControls.add(new JLabel("View"));
        calendarControls.add(calendarView);
        calendarControls.add(calendarDate);
        heading.add(headingText, BorderLayout.WEST);
        heading.add(calendarControls, BorderLayout.EAST);
        card.add(heading, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);
        card.add(scroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        JPanel pagination = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pagination.setOpaque(false);
        previousPage.addActionListener(e -> changePage(-1));
        nextPage.addActionListener(e -> changePage(1));
        pageLabel.setFont(UITheme.FONT_REGULAR);
        pageLabel.setForeground(UITheme.MUTED);
        pagination.add(previousPage);
        pagination.add(pageLabel);
        pagination.add(nextPage);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(actionButton("Reschedule", () -> withSelected(this::openBookingDialog)));
        actions.add(actionButton("Complete", () -> setStatus(AppointmentStatus.COMPLETED)));
        actions.add(actionButton("Cancel", this::confirmCancel));
        actions.add(actionButton("View Details", () -> withSelected(this::showDetails)));
        footer.add(pagination, BorderLayout.WEST);
        footer.add(actions, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private JButton actionButton(String text, Runnable action) {
        JButton button = ModernButton.secondary(text);
        button.addActionListener(e -> action.run());
        return button;
    }

    private void scheduleSearch() {
        searchTimer.restart();
    }

    private void refresh() {
        if (loading) {
            reloadRequested = true;
            return;
        }
        loading = true;
        reloadRequested = false;
        String query = searchField.getText().trim();
        Object selectedStatus = statusFilter.getSelectedItem();
        AppointmentStatus status = selectedStatus instanceof AppointmentStatus value ? value : null;
        countLabel.setText("Loading...");
        new SwingWorker<List<AppointmentSummary>, Void>() {
            @Override protected List<AppointmentSummary> doInBackground() throws SQLException {
                return appointmentService.search(query, status);
            }

            @Override protected void done() {
                loading = false;
                try {
                    LocalDate anchor = calendarView.getSelectedIndex() == 0
                            ? null : DateInput.parseRequiredIsoDate(calendarDate.getText(), "Calendar date");
                    filteredAppointments = new ArrayList<>(filterCalendar(get(), anchor));
                    appointments = sortAppointments(
                            filteredAppointments, table.getRowSorter().getSortKeys());
                    currentPage = 0;
                    renderPage();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Appointment search was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                } catch (IllegalArgumentException e) {
                    showError(e.getMessage());
                } finally {
                    if (reloadRequested) refresh();
                }
            }
        }.execute();
    }

    private List<AppointmentSummary> filterCalendar(List<AppointmentSummary> results, LocalDate anchor) {
        if (anchor == null) return results;
        String view = (String) calendarView.getSelectedItem();
        LocalDate start;
        LocalDate end;
        if ("Day".equals(view)) {
            start = anchor;
            end = anchor;
        } else if ("Week".equals(view)) {
            start = anchor.minusDays(anchor.getDayOfWeek().getValue() - 1L);
            end = start.plusDays(6);
        } else {
            start = anchor.withDayOfMonth(1);
            end = start.plusMonths(1).minusDays(1);
        }
        return results.stream().filter(summary -> {
            LocalDate date = summary.getAppointment().getDate();
            return !date.isBefore(start) && !date.isAfter(end);
        }).toList();
    }

    private void changePage(int offset) {
        int pageCount = Math.max(1, (appointments.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        currentPage = Math.max(0, Math.min(pageCount - 1, currentPage + offset));
        renderPage();
    }

    private void renderPage() {
        tableModel.setRowCount(0);
        int start = currentPage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, appointments.size());
        for (int i = start; i < end; i++) {
            AppointmentSummary summary = appointments.get(i);
            Appointment appointment = summary.getAppointment();
            tableModel.addRow(new Object[]{appointment.getId(), summary.getPatientName(),
                    summary.getDoctorName(), appointment.getDate(), appointment.getTime(),
                    appointment.getDurationMinutes() + " min", appointment.getStatus().getLabel()});
        }
        int pageCount = Math.max(1, (appointments.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        pageLabel.setText("Page " + (currentPage + 1) + " of " + pageCount);
        previousPage.setEnabled(currentPage > 0);
        nextPage.setEnabled(currentPage + 1 < pageCount);
        countLabel.setText(appointments.size() + " appointment(s)");
    }

    static List<AppointmentSummary> sortAppointments(
            List<AppointmentSummary> source, List<? extends RowSorter.SortKey> sortKeys) {
        List<AppointmentSummary> sorted = new ArrayList<>(source);
        Comparator<AppointmentSummary> comparator = null;
        for (RowSorter.SortKey sortKey : sortKeys) {
            if (sortKey.getSortOrder() == SortOrder.UNSORTED) continue;
            Comparator<AppointmentSummary> columnComparator = switch (sortKey.getColumn()) {
                case 0 -> Comparator.comparingLong(summary -> summary.getAppointment().getId());
                case 1 -> Comparator.comparing(AppointmentSummary::getPatientName,
                        String.CASE_INSENSITIVE_ORDER);
                case 2 -> Comparator.comparing(AppointmentSummary::getDoctorName,
                        String.CASE_INSENSITIVE_ORDER);
                case 3 -> Comparator.comparing(summary -> summary.getAppointment().getDate());
                case 4 -> Comparator.comparing(summary -> summary.getAppointment().getTime());
                case 5 -> Comparator.comparingInt(
                        summary -> summary.getAppointment().getDurationMinutes());
                case 6 -> Comparator.comparing(
                        summary -> summary.getAppointment().getStatus().getLabel(),
                        String.CASE_INSENSITIVE_ORDER);
                default -> throw new IllegalArgumentException("Unsupported appointment sort column.");
            };
            if (sortKey.getSortOrder() == SortOrder.DESCENDING) {
                columnComparator = columnComparator.reversed();
            }
            comparator = comparator == null ? columnComparator : comparator.thenComparing(columnComparator);
        }
        if (comparator != null) sorted.sort(comparator);
        return sorted;
    }

    private void openBookingDialog(AppointmentSummary summary) {
        new SwingWorker<ReferenceData, Void>() {
            @Override protected ReferenceData doInBackground() throws SQLException {
                return new ReferenceData(patientService.search(""), doctorService.search("", ""));
            }

            @Override protected void done() {
                try {
                    openBookingForm(summary, get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Loading patient and doctor lists was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                }
            }
        }.execute();
    }

    private void openBookingForm(AppointmentSummary summary, ReferenceData referenceData) {
        Appointment current = summary == null ? null : summary.getAppointment();
        JComboBox<Patient> patientBox = new JComboBox<>(referenceData.patients().toArray(Patient[]::new));
        patientBox.setRenderer(new DefaultListCellRenderer() {
            @Override public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> list, Object value, int index, boolean selected, boolean focus) {
                String label = value instanceof Patient patient
                        ? patient.getId() + " · " + patient.getFullName()
                        : "Select patient";
                return super.getListCellRendererComponent(list, label, index, selected, focus);
            }
        });
        JComboBox<Doctor> doctorBox = new JComboBox<>(referenceData.doctors().toArray(Doctor[]::new));
        doctorBox.setRenderer(new DefaultListCellRenderer() {
            @Override public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> list, Object value, int index, boolean selected, boolean focus) {
                String label = value instanceof Doctor doctor
                        ? doctor.getFullName() + " · " + doctor.getSpecialization()
                            + (doctor.isAvailable() ? "" : " (unavailable)")
                        : "Select doctor";
                return super.getListCellRendererComponent(list, label, index, selected, focus);
            }
        });
        JTextField date = new ModernTextField(current == null
                ? LocalDate.now().plusDays(1).toString() : current.getDate().toString(), 20);
        JTextField time = new ModernTextField(current == null
                ? "09:00" : current.getTime().toString(), 20);
        JTextField duration = new ModernTextField(current == null
                ? "30" : Integer.toString(current.getDurationMinutes()), 20);
        JTextField reason = new ModernTextField(current == null ? "" : nullToEmpty(current.getReason()), 20);

        JPanel form = new JPanel(new GridBagLayout());
        List<JComponent> fields = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        if (current == null) {
            fields.add(patientBox);
            labels.add("Patient");
            fields.add(doctorBox);
            labels.add("Doctor");
        } else {
            fields.add(new JLabel(summary.getPatientName()));
            labels.add("Patient");
            fields.add(new JLabel(summary.getDoctorName()));
            labels.add("Doctor");
        }
        fields.add(date);
        labels.add("Date (YYYY-MM-DD)");
        fields.add(time);
        labels.add("Time (HH:MM)");
        fields.add(duration);
        labels.add("Duration (minutes)");
        fields.add(reason);
        labels.add("Reason");
        for (int i = 0; i < fields.size(); i++) {
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0;
            c.gridy = i;
            c.insets = new Insets(5, 5, 5, 10);
            c.anchor = GridBagConstraints.LINE_END;
            form.add(new JLabel(labels.get(i) + ":"), c);
            c.gridx = 1;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.anchor = GridBagConstraints.LINE_START;
            form.add(fields.get(i), c);
        }
        int result = JOptionPane.showConfirmDialog(null, form,
                current == null ? "Book Appointment" : "Reschedule Appointment",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        try {
            LocalDate appointmentDate = DateInput.parseRequiredIsoDate(date.getText(), "Appointment date");
            LocalTime appointmentTime = LocalTime.parse(time.getText().trim());
            int minutes = Integer.parseInt(duration.getText().trim());
            if (current == null) {
                Patient patient = (Patient) patientBox.getSelectedItem();
                Doctor doctor = (Doctor) doctorBox.getSelectedItem();
                if (patient == null || doctor == null) {
                    showError("Select an existing patient and doctor.");
                    return;
                }
                Appointment appointment = new Appointment(0, patient.getId(), doctor.getId(),
                        appointmentDate, appointmentTime, minutes, reason.getText(),
                        AppointmentStatus.SCHEDULED, LocalDateTime.now());
                save(() -> appointmentService.book(appointment));
            } else {
                save(() -> appointmentService.reschedule(current.getId(),
                        appointmentDate, appointmentTime, minutes));
            }
        } catch (DateTimeParseException | NumberFormatException e) {
            showError("Enter a valid date, time and whole-number duration.");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    private void setStatus(AppointmentStatus status) {
        withSelected(summary -> {
            new SwingWorker<Boolean, Void>() {
                @Override protected Boolean doInBackground() throws SQLException {
                    return appointmentService.updateStatus(summary.getAppointment().getId(), status);
                }

                @Override protected void done() {
                    try {
                        if (!get()) showError("Only scheduled or pending appointments can be updated.");
                        refresh();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        showError("Appointment status update was interrupted.");
                    } catch (ExecutionException e) {
                        showError(messageFor(e.getCause()));
                    }
                }
            }.execute();
        });
    }

    private void confirmCancel() {
        withSelected(summary -> {
            int choice = JOptionPane.showConfirmDialog(null,
                    "Cancel appointment #" + summary.getAppointment().getId() + "?",
                    "Confirm Cancellation", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice == JOptionPane.YES_OPTION) setStatusFor(summary, AppointmentStatus.CANCELLED);
        });
    }

    private void setStatusFor(AppointmentSummary summary, AppointmentStatus status) {
        new SwingWorker<Boolean, Void>() {
            @Override protected Boolean doInBackground() throws SQLException {
                return appointmentService.updateStatus(summary.getAppointment().getId(), status);
            }

            @Override protected void done() {
                try {
                    if (!get()) showError("Only scheduled or pending appointments can be updated.");
                    refresh();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Appointment status update was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                }
            }
        }.execute();
    }

    private void showDetails(AppointmentSummary summary) {
        Appointment appointment = summary.getAppointment();
        String details = "Appointment ID: " + appointment.getId()
                + "\nPatient: " + summary.getPatientName()
                + "\nDoctor: " + summary.getDoctorName()
                + "\nDate: " + appointment.getDate()
                + "\nTime: " + appointment.getTime()
                + "\nDuration: " + appointment.getDurationMinutes() + " minutes"
                + "\nStatus: " + appointment.getStatus().getLabel()
                + "\nReason: " + nullToEmpty(appointment.getReason());
        JOptionPane.showMessageDialog(null, details, "Appointment Details",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void withSelected(java.util.function.Consumer<AppointmentSummary> action) {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            showError("Select an appointment first.");
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        long id = ((Number) tableModel.getValueAt(modelRow, 0)).longValue();
        appointments.stream()
                .filter(summary -> summary.getAppointment().getId() == id)
                .findFirst().ifPresent(action);
    }

    private void save(SqlWork action) {
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                action.run();
                return null;
            }

            @Override protected void done() {
                try {
                    get();
                    refresh();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Appointment save was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                }
            }
        }.execute();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(null, message, "Appointment Management", JOptionPane.ERROR_MESSAGE);
    }

    private String messageFor(Throwable cause) {
        if (cause instanceof IllegalArgumentException) return cause.getMessage();
        if (cause instanceof SQLException sql && sql.getSQLState() != null
                && sql.getSQLState().startsWith("23")) {
            return "The selected doctor is already booked for that time.";
        }
        return "Appointment operation failed: " + cause.getMessage();
    }

    private String nullToEmpty(String value) { return value == null ? "" : value; }

    @FunctionalInterface
    private interface SqlWork {
        Object run() throws Exception;
    }

    private record ReferenceData(List<Patient> patients, List<Doctor> doctors) {}
}
