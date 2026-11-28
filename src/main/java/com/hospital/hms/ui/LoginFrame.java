package com.hospital.hms.ui;

import com.hospital.hms.dao.AdminDAO;
import com.hospital.hms.exception.AuthenticationException;
import com.hospital.hms.model.Admin;
import com.hospital.hms.service.AuthenticationService;
import com.hospital.hms.ui.components.ModernButton;
import com.hospital.hms.ui.components.ModernTextField;
import com.hospital.hms.ui.components.RoundedPanel;
import com.hospital.hms.ui.theme.UITheme;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.prefs.Preferences;
import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.JToggleButton;

public final class LoginFrame extends JFrame {
    private final Preferences preferences = Preferences.userRoot().node("com/hospital/hms");
    private final AuthenticationService authenticationService =
            new AuthenticationService(new AdminDAO());
    private final JTextField usernameField = new ModernTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JLabel messageLabel = new JLabel(" ");
    private final ModernButton loginButton =
            new ModernButton("Sign in", UITheme.BLUE, UITheme.BLUE_DARK, 12);
    private final JCheckBox rememberBox = new JCheckBox("Remember username");
    private final JToggleButton showPasswordButton = new JToggleButton("Show");

    public LoginFrame() {
        super("VitraCare");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(980, 650));
        setSize(1180, 720);
        setLocationRelativeTo(null);
        setResizable(true);
        setContentPane(createContent());
        applyTextStyles();
    }

    private JPanel createContent() {
        JPanel root = new JPanel(new GridLayout(1, 2));
        root.setBackground(UITheme.WHITE);
        root.add(createBrandPanel());
        root.add(createFormPanel());
        return root;
    }

    private JPanel createBrandPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new GridBagLayout());
        panel.setBackground(UITheme.NAVY);
        panel.setBorder(BorderFactory.createEmptyBorder(48, 64, 48, 64));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        RoundedPanel logo = new RoundedPanel(18);
        logo.setBackground(new Color(255, 255, 255, 24));
        logo.setPreferredSize(new Dimension(72, 72));
        logo.setLayout(new BorderLayout());
        JLabel logoIcon = new JLabel(IconFactory.hospital(42, Color.WHITE));
        logoIcon.setHorizontalAlignment(SwingConstants.CENTER);
        logo.add(logoIcon);
        c.gridy = 0;
        panel.add(logo, c);

        c.gridy = 1;
        c.insets = new Insets(28, 0, 8, 0);
        JLabel title = new JLabel("<html><body>VitraCare</body></html>");
        title.setFont(new Font("Segoe UI", Font.BOLD, 38));
        title.setForeground(Color.WHITE);
        panel.add(title, c);

        c.gridy = 2;
        c.insets = new Insets(8, 0, 0, 0);
        JLabel subtitle = new JLabel("<html><body style='width:360px'>One secure workspace for patients, "
                + "care teams, appointments and operations.</body></html>");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        subtitle.setForeground(new Color(184, 198, 224));
        panel.add(subtitle, c);

        c.gridy = 3;
        c.insets = new Insets(48, 0, 0, 0);
        JLabel status = new JLabel("  Secure clinical workspace");
        status.setIcon(IconFactory.plus(16, new Color(93, 208, 159)));
        status.setForeground(new Color(210, 221, 239));
        status.setFont(UITheme.FONT_MEDIUM);
        panel.add(status, c);
        return panel;
    }

    private JPanel createFormPanel() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(UITheme.CANVAS);
        outer.setBorder(BorderFactory.createEmptyBorder(40, 70, 40, 70));

        RoundedPanel card = new RoundedPanel(22);
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createEmptyBorder(48, 52, 44, 52));
        card.setLayout(new GridBagLayout());

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;

        c.gridy = 0;
        JLabel welcome = new JLabel("Welcome back");
        welcome.setFont(new Font("Segoe UI", Font.BOLD, 30));
        welcome.setForeground(UITheme.TEXT);
        card.add(welcome, c);

        c.gridy = 1;
        c.insets = new Insets(8, 0, 28, 0);
        JLabel instruction = new JLabel("Sign in to manage your hospital");
        instruction.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        instruction.setForeground(UITheme.MUTED);
        card.add(instruction, c);

        c.gridy = 2;
        c.insets = new Insets(0, 0, 8, 0);
        JLabel usernameLabel = new JLabel("Username");
        usernameLabel.setFont(UITheme.FONT_MEDIUM);
        usernameLabel.setForeground(UITheme.TEXT);
        card.add(usernameLabel, c);

        c.gridy = 3;
        c.insets = new Insets(0, 0, 18, 0);
        styleField(usernameField);
        usernameField.setText(preferences.get("rememberedUsername", ""));
        card.add(usernameField, c);

        c.gridy = 4;
        c.insets = new Insets(0, 0, 8, 0);
        JLabel passwordLabel = new JLabel("Password");
        passwordLabel.setFont(UITheme.FONT_MEDIUM);
        passwordLabel.setForeground(UITheme.TEXT);
        card.add(passwordLabel, c);

        c.gridy = 5;
        c.insets = new Insets(0, 0, 14, 0);
        styleField(passwordField);
        card.add(passwordField, c);

        c.gridy = 6;
        c.insets = new Insets(0, 0, 12, 0);
        showPasswordButton.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        showPasswordButton.setForeground(UITheme.MUTED);
        showPasswordButton.setOpaque(false);
        showPasswordButton.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        showPasswordButton.setFocusPainted(false);
        showPasswordButton.addActionListener(e -> {
            passwordField.setEchoChar(showPasswordButton.isSelected() ? (char) 0 : '\u2022');
            showPasswordButton.setText(showPasswordButton.isSelected() ? "Hide" : "Show");
        });
        JPanel passwordOptions = new JPanel(new BorderLayout());
        passwordOptions.setOpaque(false);
        passwordOptions.add(showPasswordButton, BorderLayout.EAST);
        card.add(passwordOptions, c);

        c.gridy = 7;
        c.insets = new Insets(0, 0, 12, 0);
        rememberBox.setForeground(UITheme.MUTED);
        rememberBox.setFont(UITheme.FONT_REGULAR);
        rememberBox.setOpaque(false);
        rememberBox.setSelected(!preferences.get("rememberedUsername", "").isBlank());
        card.add(rememberBox, c);

        c.gridy = 8;
        c.insets = new Insets(0, 0, 10, 0);
        messageLabel.setForeground(UITheme.DANGER);
        messageLabel.setFont(UITheme.FONT_REGULAR);
        card.add(messageLabel, c);

        c.gridy = 9;
        c.insets = new Insets(4, 0, 0, 0);
        loginButton.setFont(new Font("Segoe UI", Font.BOLD, 15));
        loginButton.setPreferredSize(new Dimension(260, 48));
        loginButton.addActionListener(e -> submitLogin());
        card.add(loginButton, c);

        KeyAdapter enterToLogin = new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) submitLogin();
            }
        };
        usernameField.addKeyListener(enterToLogin);
        passwordField.addKeyListener(enterToLogin);

        outer.add(card);
        return outer;
    }

    private void styleField(JTextField field) {
        field.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        field.setForeground(UITheme.TEXT);
        field.setCaretColor(UITheme.BLUE);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        field.setPreferredSize(new Dimension(260, 46));
    }

    private void applyTextStyles() {
        getRootPane().setDefaultButton(loginButton);
    }

    private void submitLogin() {
        if (loginButton.isEnabled() && loginButton.getText().equals("Signing in...")) return;
        loginButton.setEnabled(false);
        loginButton.setText("Signing in...");
        messageLabel.setForeground(UITheme.MUTED);
        messageLabel.setText("Authenticating securely...");

        char[] password = passwordField.getPassword();
        String username = usernameField.getText().trim();
        new SwingWorker<Admin, Void>() {
            @Override
            protected Admin doInBackground() throws Exception {
                Thread.sleep(600);
                return authenticationService.authenticate(username, password);
            }

            @Override
            protected void done() {
                java.util.Arrays.fill(password, '\0');
                loginButton.setEnabled(true);
                loginButton.setText("Sign in");
                try {
                    Admin admin = get();
                    rememberUsername(username);
                    passwordField.setText("");
                    dispose();
                    new DashboardFrame(admin).setVisible(true);
                } catch (java.util.concurrent.ExecutionException e) {
                    Throwable cause = e.getCause();
                    messageLabel.setForeground(UITheme.DANGER);
                    messageLabel.setText(cause instanceof AuthenticationException ae
                            ? ae.getMessage()
                            : "Authentication could not be completed.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    messageLabel.setText("Authentication was interrupted.");
                }
            }
        }.execute();
    }

    private void rememberUsername(String username) {
        if (rememberBox.isSelected()) {
            preferences.put("rememberedUsername", username);
        } else {
            preferences.remove("rememberedUsername");
        }
    }
}
