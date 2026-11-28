package com.hospital.hms.ui.settings;

import com.hospital.hms.config.AppConfig;
import com.hospital.hms.model.Admin;
import com.hospital.hms.ui.components.ModernButton;
import com.hospital.hms.ui.components.RoundedPanel;
import com.hospital.hms.ui.theme.UITheme;
import com.hospital.hms.util.AppPreferences;
import com.hospital.hms.util.DatabaseConnection;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.Connection;
import java.sql.SQLException;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingWorker;

public final class SettingsPanel {
    private final Admin admin;
    private final JLabel connectionStatus = new JLabel();
    private final ModernButton testConnection =
            new ModernButton("Test database connection", UITheme.BLUE, UITheme.BLUE_DARK, 9);

    public SettingsPanel(Admin admin) {
        this.admin = admin;
    }

    public JPanel createView() {
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new javax.swing.BoxLayout(content, javax.swing.BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));
        content.add(createPreferences());
        content.add(javax.swing.Box.createVerticalStrut(14));
        content.add(createConnection());
        content.add(javax.swing.Box.createVerticalStrut(14));
        content.add(createAccount());
        content.add(javax.swing.Box.createVerticalStrut(14));
        content.add(createAbout());

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(UITheme.CANVAS);
        root.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        root.add(createHeader(), BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UITheme.CANVAS);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        root.add(scroll, BorderLayout.CENTER);
        return root;
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(0, 5));
        header.setOpaque(false);
        JLabel title = new JLabel("Application Settings");
        title.setFont(UITheme.FONT_TITLE);
        title.setForeground(UITheme.TEXT);
        JLabel description = new JLabel("Manage preferences and inspect this installation's status.");
        description.setFont(UITheme.FONT_REGULAR);
        description.setForeground(UITheme.MUTED);
        header.add(title, BorderLayout.NORTH);
        header.add(description, BorderLayout.SOUTH);
        return header;
    }

    private JPanel createPreferences() {
        JComboBox<Integer> range = new JComboBox<>(new Integer[]{7, 30, 90});
        range.setSelectedItem(AppPreferences.dashboardRangeDays());
        range.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override public java.awt.Component getListCellRendererComponent(
                    javax.swing.JList<?> list, Object value, int index, boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list,
                        value instanceof Integer days ? "Last " + days + " days" : value,
                        index, selected, focus);
            }
        });
        JLabel saved = muted("Saved locally for this user account.");
        ModernButton save = new ModernButton("Save preference", UITheme.BLUE, UITheme.BLUE_DARK, 9);
        save.addActionListener(e -> {
            Integer selected = (Integer) range.getSelectedItem();
            if (selected == null) return;
            AppPreferences.setDashboardRangeDays(selected);
            saved.setText("Default saved. It will apply the next time Dashboard is opened.");
        });
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        controls.setOpaque(false);
        controls.add(new JLabel("Default analytics range"));
        controls.add(range);
        controls.add(save);
        controls.add(saved);
        return section("Preferences", "Choose the default analytics window.", controls);
    }

    private JPanel createConnection() {
        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.anchor = GridBagConstraints.LINE_START;
        c.insets = new Insets(3, 0, 10, 12);

        if (AppConfig.demoMode()) {
            connectionStatus.setText("Demo mode — shared in-memory data; changes are not persisted.");
            connectionStatus.setForeground(UITheme.WARNING);
            testConnection.setEnabled(false);
        } else {
            connectionStatus.setText("MySQL mode — connection has not been tested.");
            connectionStatus.setForeground(UITheme.MUTED);
            testConnection.addActionListener(e -> testConnection());
        }
        connectionStatus.setFont(UITheme.FONT_REGULAR);
        body.add(connectionStatus, c);
        c.gridy++;
        c.insets = new Insets(0, 0, 0, 0);
        body.add(testConnection, c);
        return section("Database", "The active storage mode is based on application configuration.", body);
    }

    private JPanel createAccount() {
        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        row(body, 0, "Display name", admin.getFullName());
        row(body, 1, "Username", admin.getUsername());
        row(body, 2, "Role", admin.getRole());
        JLabel note = muted("Account details are read-only; administrator editing is not available in this build.");
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 3;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.LINE_START;
        c.insets = new Insets(10, 0, 0, 0);
        body.add(note, c);
        return section("Account", "Signed-in administrator profile.", body);
    }

    private JPanel createAbout() {
        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        row(body, 0, "Application", "VitraCare");
        row(body, 1, "Version", "1.0.0");
        row(body, 2, "Java runtime", System.getProperty("java.version"));
        row(body, 3, "JDBC TLS mode", AppConfig.demoMode() ? "Not used in demo mode" : AppConfig.dbSslMode());
        return section("About & Security", "Runtime and security configuration.", body);
    }

    private JPanel section(String title, String subtitle, JComponent body) {
        RoundedPanel card = new RoundedPanel(14);
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        card.setLayout(new BorderLayout(0, 14));
        JPanel heading = new JPanel(new BorderLayout(0, 4));
        heading.setOpaque(false);
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(UITheme.FONT_MEDIUM);
        titleLabel.setForeground(UITheme.TEXT);
        JLabel subtitleLabel = muted(subtitle);
        heading.add(titleLabel, BorderLayout.NORTH);
        heading.add(subtitleLabel, BorderLayout.SOUTH);
        card.add(heading, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        card.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
        return card;
    }

    private void row(JPanel panel, int row, String label, String value) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(4, 0, 4, 16);
        c.anchor = GridBagConstraints.LINE_START;
        c.gridx = 0;
        JLabel key = new JLabel(label);
        key.setForeground(UITheme.MUTED);
        panel.add(key, c);
        c.gridx = 1;
        c.weightx = 1;
        JLabel text = new JLabel(value == null || value.isBlank() ? "Not provided" : value);
        text.setForeground(UITheme.TEXT);
        text.setFont(UITheme.FONT_MEDIUM);
        panel.add(text, c);
    }

    private JLabel muted(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(UITheme.MUTED);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        return label;
    }

    private void testConnection() {
        testConnection.setEnabled(false);
        connectionStatus.setText("Testing database connection...");
        connectionStatus.setForeground(UITheme.MUTED);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws SQLException {
                try (Connection connection = DatabaseConnection.getConnection()) {
                    if (!connection.isValid(5)) {
                        throw new SQLException("The server did not confirm a valid connection.");
                    }
                }
                return null;
            }

            @Override protected void done() {
                testConnection.setEnabled(true);
                try {
                    get();
                    connectionStatus.setText("MySQL connection succeeded.");
                    connectionStatus.setForeground(UITheme.SUCCESS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    connectionStatus.setText("Connection test interrupted.");
                    connectionStatus.setForeground(UITheme.DANGER);
                } catch (java.util.concurrent.ExecutionException e) {
                    Throwable cause = e.getCause();
                    connectionStatus.setText("Connection failed: "
                            + (cause == null ? "unknown error" : cause.getMessage()));
                    connectionStatus.setForeground(UITheme.DANGER);
                }
            }
        }.execute();
    }
}
