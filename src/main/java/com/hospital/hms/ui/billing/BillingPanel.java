package com.hospital.hms.ui.billing;

import com.hospital.hms.model.BillSummary;
import com.hospital.hms.model.Patient;
import com.hospital.hms.model.Payment;
import com.hospital.hms.service.BillingService;
import com.hospital.hms.service.PatientService;
import com.hospital.hms.ui.IconFactory;
import com.hospital.hms.ui.components.ModernButton;
import com.hospital.hms.ui.components.RoundedPanel;
import com.hospital.hms.ui.components.DataModeBadge;
import com.hospital.hms.ui.components.ModernTable;
import com.hospital.hms.ui.components.ModernTextField;
import com.hospital.hms.ui.components.SearchField;
import com.hospital.hms.ui.theme.UITheme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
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
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

public final class BillingPanel {
    private final BillingService billingService;
    private final PatientService patientService;
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Bill ID", "Patient", "Appointment", "Bill Date", "Total", "Paid", "Balance", "Status"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new ModernTable(tableModel);
    private final JTextField searchField = new SearchField("Search bills");
    private final JLabel countLabel = new JLabel("Loading bills...");
    private final Timer searchTimer;
    private List<BillSummary> bills = new ArrayList<>();
    private boolean loading;
    private boolean reloadRequested;

    public BillingPanel(BillingService billingService, PatientService patientService) {
        this.billingService = billingService;
        this.patientService = patientService;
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
        createBill();
    }

    public void searchFor(String query) {
        searchField.setText(query);
        searchTimer.restart();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 12));
        header.setOpaque(false);
        JPanel titleBlock = new JPanel(new BorderLayout(0, 4));
        titleBlock.setOpaque(false);
        JLabel title = new JLabel("Billing & Payments");
        title.setFont(UITheme.FONT_TITLE);
        title.setForeground(UITheme.TEXT);
        JLabel description = new JLabel("Generate invoices and track outstanding balances.");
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
        searchField.setPreferredSize(new Dimension(220, 38));
        searchField.setToolTipText("Search by bill ID, patient ID or patient name");
        searchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { scheduleSearch(); }
            @Override public void removeUpdate(DocumentEvent e) { scheduleSearch(); }
            @Override public void changedUpdate(DocumentEvent e) { scheduleSearch(); }
        });
        ModernButton add = new ModernButton("New Bill", UITheme.BLUE, UITheme.BLUE_DARK, 10);
        add.setIcon(IconFactory.plus(16, Color.WHITE));
        add.addActionListener(e -> createBill());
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
        JLabel title = new JLabel("Billing History");
        title.setFont(UITheme.FONT_MEDIUM);
        title.setForeground(UITheme.TEXT);
        countLabel.setFont(UITheme.FONT_REGULAR);
        countLabel.setForeground(UITheme.MUTED);
        heading.add(title, BorderLayout.WEST);
        heading.add(countLabel, BorderLayout.EAST);
        card.add(heading, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);
        card.add(scroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(actionButton("Record Payment", this::recordPayment));
        actions.add(actionButton("View Invoice", () -> withSelected(this::showInvoice)));
        actions.add(actionButton("Print Invoice", () -> withSelected(this::printInvoice)));
        actions.add(actionButton("Cancel Bill", this::cancelBill));
        card.add(actions, BorderLayout.SOUTH);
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
        countLabel.setText("Loading...");
        new SwingWorker<List<BillSummary>, Void>() {
            @Override protected List<BillSummary> doInBackground() throws SQLException {
                return billingService.search(query);
            }

            @Override protected void done() {
                loading = false;
                try {
                    bills = get();
                    tableModel.setRowCount(0);
                    for (BillSummary summary : bills) {
                        var bill = summary.getBill();
                        tableModel.addRow(new Object[]{bill.getId(), summary.getPatientName(),
                                bill.getAppointmentId() == null ? "" : bill.getAppointmentId(),
                                bill.getBillDate(), bill.getTotalAmount(), summary.getAmountPaid(),
                                summary.getBalance(), bill.getPaymentStatus().getLabel()});
                    }
                    countLabel.setText(bills.size() + " bill(s)");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Bill search was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                } finally {
                    if (reloadRequested) refresh();
                }
            }
        }.execute();
    }

    private void createBill() {
        new SwingWorker<List<Patient>, Void>() {
            @Override protected List<Patient> doInBackground() throws SQLException {
                return patientService.search("");
            }

            @Override protected void done() {
                try {
                    showBillForm(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Loading patient list was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                }
            }
        }.execute();
    }

    private void showBillForm(List<Patient> patients) {
        JComboBox<Patient> patientBox = new JComboBox<>(patients.toArray(Patient[]::new));
        patientBox.setRenderer(new DefaultListCellRenderer() {
            @Override public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> list, Object value, int index, boolean selected, boolean focus) {
                String label = value instanceof Patient patient
                        ? patient.getId() + " · " + patient.getFullName()
                        : "Select patient";
                return super.getListCellRendererComponent(list, label, index, selected, focus);
            }
        });
        JTextField appointment = new ModernTextField(18);
        JTextField consultation = new ModernTextField("0.00", 18);
        JTextField additional = new ModernTextField("0.00", 18);
        JTextField discount = new ModernTextField("0.00", 18);
        JTextField tax = new ModernTextField("0.00", 18);
        JPanel form = new JPanel(new GridBagLayout());
        List<JComponent> fields = List.of(patientBox, appointment, consultation, additional, discount, tax);
        String[] labels = {"Patient", "Appointment ID (optional)", "Consultation charges",
                "Additional charges", "Discount", "Tax"};
        for (int i = 0; i < fields.size(); i++) {
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0;
            c.gridy = i;
            c.insets = new Insets(5, 5, 5, 10);
            c.anchor = GridBagConstraints.LINE_END;
            form.add(new JLabel(labels[i] + ":"), c);
            c.gridx = 1;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.anchor = GridBagConstraints.LINE_START;
            form.add(fields.get(i), c);
        }
        int result = JOptionPane.showConfirmDialog(null, form, "Generate Bill",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        try {
            Patient patient = (Patient) patientBox.getSelectedItem();
            if (patient == null) {
                showError("Select an existing patient.");
                return;
            }
            String appointmentText = appointment.getText().trim();
            Long appointmentId = appointmentText.isEmpty() ? null : Long.valueOf(appointmentText);
            BigDecimal consultationAmount = amount(consultation.getText());
            BigDecimal additionalAmount = amount(additional.getText());
            BigDecimal discountAmount = amount(discount.getText());
            BigDecimal taxAmount = amount(tax.getText());
            save(() -> billingService.createBill(patient.getId(), appointmentId, consultationAmount,
                    additionalAmount, discountAmount, taxAmount));
        } catch (NumberFormatException e) {
            showError("Enter a valid appointment ID and monetary amounts.");
        }
    }

    private void recordPayment() {
        withSelected(summary -> {
            JTextField amount = new ModernTextField(summary.getBalance().toPlainString(), 18);
            JComboBox<String> method = new JComboBox<>(new String[]{"Cash", "Card", "Bank Transfer", "Insurance"});
            JTextField reference = new ModernTextField(18);
            JPanel form = new JPanel(new GridBagLayout());
            addFormRow(form, 0, "Outstanding balance", new JLabel(summary.getBalance().toPlainString()));
            addFormRow(form, 1, "Payment amount", amount);
            addFormRow(form, 2, "Payment method", method);
            addFormRow(form, 3, "Reference number (optional)", reference);
            int choice = JOptionPane.showConfirmDialog(null, form, "Record Payment",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) return;
            try {
                BigDecimal paymentAmount = amount(amount.getText());
                save(() -> billingService.recordPayment(summary.getBill().getId(), paymentAmount,
                        (String) method.getSelectedItem(), reference.getText()));
            } catch (NumberFormatException e) {
                showError("Enter a valid payment amount.");
            }
        });
    }

    private void cancelBill() {
        withSelected(summary -> {
            int choice = JOptionPane.showConfirmDialog(null,
                    "Cancel bill #" + summary.getBill().getId() + "?",
                    "Confirm Cancellation", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice == JOptionPane.YES_OPTION) {
                save(() -> billingService.cancel(summary.getBill().getId()));
            }
        });
    }

    private void showInvoice(BillSummary summary) {
        new SwingWorker<List<Payment>, Void>() {
            @Override protected List<Payment> doInBackground() throws SQLException {
                return billingService.paymentsForBill(summary.getBill().getId());
            }

            @Override protected void done() {
                try {
                    JTextArea invoice = new JTextArea(invoiceText(summary, get()), 18, 54);
                    invoice.setEditable(false);
                    invoice.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 13));
                    JOptionPane.showMessageDialog(null, new JScrollPane(invoice),
                            "Invoice #" + summary.getBill().getId(), JOptionPane.INFORMATION_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Loading invoice payments was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                }
            }
        }.execute();
    }

    private void printInvoice(BillSummary summary) {
        JTextArea invoice = new JTextArea(invoiceText(summary, List.of()), 24, 60);
        invoice.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 13));
        try {
            invoice.print();
        } catch (java.awt.print.PrinterException e) {
            showError("Invoice could not be printed: " + e.getMessage());
        }
    }

    private String invoiceText(BillSummary summary, List<Payment> payments) {
        var bill = summary.getBill();
        StringBuilder text = new StringBuilder("HOSPITAL MANAGEMENT SYSTEM\n")
                .append("INVOICE #").append(bill.getId()).append('\n')
                .append("Patient: ").append(summary.getPatientName()).append(" (ID ")
                .append(bill.getPatientId()).append(")\n")
                .append("Appointment: ").append(bill.getAppointmentId() == null
                        ? "Not linked" : bill.getAppointmentId()).append('\n')
                .append("Bill date: ").append(bill.getBillDate()).append("\n\n")
                .append("Consultation: ").append(bill.getConsultationCharges()).append('\n')
                .append("Additional:   ").append(bill.getAdditionalCharges()).append('\n')
                .append("Discount:     ").append(bill.getDiscount()).append('\n')
                .append("Tax:          ").append(bill.getTax()).append('\n')
                .append("------------------------------\n")
                .append("Total:        ").append(bill.getTotalAmount()).append('\n')
                .append("Paid:         ").append(summary.getAmountPaid()).append('\n')
                .append("Balance:      ").append(summary.getBalance()).append('\n')
                .append("Status:       ").append(bill.getPaymentStatus().getLabel()).append('\n');
        if (!payments.isEmpty()) {
            text.append("\nPayments:\n");
            for (Payment payment : payments) {
                text.append(payment.getPaidAt()).append(" · ").append(payment.getPaymentMethod())
                        .append(" · ").append(payment.getAmount()).append('\n');
            }
        }
        return text.toString();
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
                    showError("Billing operation was interrupted.");
                } catch (ExecutionException e) {
                    showError(messageFor(e.getCause()));
                }
            }
        }.execute();
    }

    private void addFormRow(JPanel form, int row, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row;
        c.insets = new Insets(5, 5, 5, 10);
        c.anchor = GridBagConstraints.LINE_END;
        form.add(new JLabel(label + ":"), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.LINE_START;
        form.add(field, c);
    }

    private BigDecimal amount(String text) {
        return new BigDecimal(text.trim());
    }

    private void withSelected(java.util.function.Consumer<BillSummary> action) {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            showError("Select a bill first.");
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        long id = ((Number) tableModel.getValueAt(modelRow, 0)).longValue();
        bills.stream().filter(summary -> summary.getBill().getId() == id).findFirst().ifPresent(action);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(null, message, "Billing & Payments", JOptionPane.ERROR_MESSAGE);
    }

    private String messageFor(Throwable cause) {
        if (cause instanceof IllegalArgumentException) return cause.getMessage();
        if (cause instanceof SQLException sql && sql.getSQLState() != null
                && sql.getSQLState().startsWith("23")) {
            return "A bill is already linked to this appointment or the selected record is invalid.";
        }
        return "Billing operation failed: " + cause.getMessage();
    }

    @FunctionalInterface
    private interface SqlWork {
        Object run() throws Exception;
    }
}
