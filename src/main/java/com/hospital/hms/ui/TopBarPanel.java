package com.hospital.hms.ui;

import com.hospital.hms.model.Admin;
import com.hospital.hms.config.AppConfig;
import com.hospital.hms.ui.components.ModernButton;
import com.hospital.hms.ui.components.SearchField;
import com.hospital.hms.ui.theme.UITheme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JButton;
import javax.swing.KeyStroke;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

public final class TopBarPanel extends JPanel {
    private final JLabel titleLabel = new JLabel("Dashboard");
    private final JTextField searchField = new SearchField("Search patients, doctors, appointments...");
    private final JButton notificationButton = new JButton(IconFactory.bell(20, UITheme.MUTED));
    private final JPopupMenu notificationMenu = new JPopupMenu();
    private final Admin admin;
    private final Runnable logoutAction;
    private final Runnable refreshNotifications;
    private final Consumer<String> searchAction;
    private final Consumer<String> navigationAction;
    private List<Notice> notices = List.of();

    public TopBarPanel(Admin admin, Runnable toggleSidebar, Consumer<String> searchAction,
                       Consumer<String> navigationAction, Runnable refreshNotifications,
                       Runnable logoutAction) {
        this.admin = admin;
        this.searchAction = searchAction;
        this.navigationAction = navigationAction;
        this.refreshNotifications = refreshNotifications;
        this.logoutAction = logoutAction;
        setPreferredSize(new Dimension(0, 76));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER));
        setLayout(new BorderLayout());

        JPanel left = new JPanel(new BorderLayout(14, 0));
        left.setOpaque(false);
        left.setBorder(BorderFactory.createEmptyBorder(12, 18, 10, 12));
        JButton menu = new JButton(IconFactory.menu(20, UITheme.MUTED));
        menu.setToolTipText("Collapse or expand navigation");
        menu.setFocusPainted(false);
        menu.setBorderPainted(false);
        menu.setContentAreaFilled(false);
        menu.addActionListener(e -> toggleSidebar.run());
        left.add(menu, BorderLayout.WEST);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        titleLabel.setForeground(UITheme.TEXT);
        JPanel titleWrap = new JPanel(new BorderLayout());
        titleWrap.setOpaque(false);
        titleWrap.add(titleLabel, BorderLayout.CENTER);
        left.add(titleWrap, BorderLayout.CENTER);
        add(left, BorderLayout.WEST);

        JPanel searchWrap = new JPanel(new BorderLayout(8, 0));
        searchWrap.setOpaque(false);
        searchWrap.setBorder(BorderFactory.createEmptyBorder(18, 12, 18, 12));
        searchField.setPreferredSize(new Dimension(300, 38));
        searchField.setToolTipText("Search across patients, doctors, appointments, medical records and bills");
        searchField.addActionListener(e -> {
            String query = searchField.getText().trim();
            if (!query.isEmpty()) searchAction.accept(query);
        });
        searchField.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("control K"), "focusGlobalSearch");
        searchField.getActionMap().put("focusGlobalSearch", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                searchField.requestFocusInWindow();
                searchField.selectAll();
            }
        });
        searchWrap.add(new JLabel(IconFactory.search(18, UITheme.MUTED)), BorderLayout.WEST);
        searchWrap.add(searchField, BorderLayout.CENTER);
        add(searchWrap, BorderLayout.CENTER);

        JPanel right = new JPanel(new BorderLayout(10, 0));
        right.setOpaque(false);
        right.setBorder(BorderFactory.createEmptyBorder(12, 0, 12, 16));
        notificationButton.setToolTipText("Notifications");
        notificationButton.setFocusPainted(false);
        notificationButton.setBorderPainted(false);
        notificationButton.setContentAreaFilled(false);
        notificationButton.addActionListener(e -> refreshNotifications.run());
        right.add(notificationButton, BorderLayout.WEST);

        JPanel profile = new JPanel(new BorderLayout(8, 0));
        profile.setOpaque(false);
        profile.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        JLabel avatar = new JLabel(initials(admin.getFullName()));
        avatar.setOpaque(true);
        avatar.setBackground(UITheme.BLUE_LIGHT);
        avatar.setForeground(UITheme.BLUE_DARK);
        avatar.setFont(UITheme.FONT_MEDIUM);
        avatar.setHorizontalAlignment(SwingConstants.CENTER);
        avatar.setPreferredSize(new Dimension(40, 40));
        JPanel identity = new JPanel(new BorderLayout());
        identity.setOpaque(false);
        JLabel name = new JLabel(admin.getFullName());
        name.setFont(UITheme.FONT_MEDIUM);
        name.setForeground(UITheme.TEXT);
        JLabel role = new JLabel(admin.getRole());
        role.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        role.setForeground(UITheme.MUTED);
        identity.add(name, BorderLayout.NORTH);
        identity.add(role, BorderLayout.SOUTH);
        profile.add(avatar, BorderLayout.WEST);
        profile.add(identity, BorderLayout.CENTER);
        profile.setToolTipText("Administrator profile and account options");
        java.awt.event.MouseAdapter profileAction = new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { showProfileMenu(profile); }
        };
        profile.addMouseListener(profileAction);
        avatar.addMouseListener(profileAction);
        identity.addMouseListener(profileAction);
        name.addMouseListener(profileAction);
        role.addMouseListener(profileAction);
        right.add(profile, BorderLayout.CENTER);
        add(right, BorderLayout.EAST);
    }

    public void setNotifications(List<Notice> notices) {
        this.notices = List.copyOf(notices);
        notificationButton.setText(this.notices.isEmpty() ? "" : Integer.toString(this.notices.size()));
        notificationButton.setForeground(this.notices.isEmpty() ? UITheme.MUTED : UITheme.DANGER);
        notificationButton.setFont(new Font("Segoe UI", Font.BOLD, 11));
    }

    public void showNotifications() {
        notificationMenu.removeAll();
        JMenuItem heading = new JMenuItem("Notifications");
        heading.setEnabled(false);
        notificationMenu.add(heading);
        if (AppConfig.demoMode()) {
            JMenuItem demo = new JMenuItem("DEMO DATA - in-memory only");
            demo.setEnabled(false);
            notificationMenu.add(demo);
        }
        if (notices.isEmpty()) {
            JMenuItem empty = new JMenuItem("No new operational alerts");
            empty.setEnabled(false);
            notificationMenu.add(empty);
        } else {
            for (Notice notice : notices) {
                JMenuItem item = new JMenuItem(notice.message());
                item.addActionListener(e -> navigationAction.accept(notice.moduleId()));
                notificationMenu.add(item);
            }
        }
        notificationMenu.show(notificationButton, 0, notificationButton.getHeight());
    }

    private void showProfileMenu(JPanel profile) {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem view = new JMenuItem("View Profile");
        view.addActionListener(e -> javax.swing.JOptionPane.showMessageDialog(this,
                "Name: " + admin.getFullName() + "\nUsername: " + admin.getUsername()
                        + "\nRole: " + admin.getRole(),
                "Administrator Profile", javax.swing.JOptionPane.INFORMATION_MESSAGE));
        JMenuItem logout = new JMenuItem("Log out");
        logout.addActionListener(e -> logoutAction.run());
        menu.add(view);
        menu.addSeparator();
        menu.add(logout);
        menu.show(profile, 0, profile.getHeight());
    }

    private String initials(String fullName) {
        String[] parts = fullName == null ? new String[0] : fullName.trim().split("\\s+");
        if (parts.length == 0 || parts[0].isBlank()) return "A";
        String first = parts[0].substring(0, 1);
        return parts.length > 1 ? first + parts[parts.length - 1].substring(0, 1) : first;
    }

    public void setTitle(String title) {
        titleLabel.setText(title);
    }

    public record Notice(String message, String moduleId) {}
}
