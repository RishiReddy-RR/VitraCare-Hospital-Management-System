package com.hospital.hms.ui;

import com.hospital.hms.navigation.NavigationController;
import com.hospital.hms.ui.theme.UITheme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;

public final class SidebarPanel extends JPanel {
    private final Map<String, JPanel> items = new LinkedHashMap<>();
    private final Map<String, JLabel> itemLabels = new LinkedHashMap<>();
    private final NavigationController controller;
    private final Runnable logoutAction;
    private JPanel brand;
    private JLabel brandName;
    private JPanel logoutItem;
    private JLabel logoutLabel;
    private Timer widthAnimation;
    private boolean collapsed;

    public SidebarPanel(NavigationController controller, Runnable logoutAction) {
        this.controller = controller;
        this.logoutAction = logoutAction;
        setPreferredSize(new Dimension(252, 720));
        setBackground(UITheme.NAVY);
        setLayout(new BorderLayout());
        add(createBrand(), BorderLayout.NORTH);
        add(createNavigation(), BorderLayout.CENTER);
        add(createLogout(), BorderLayout.SOUTH);
    }

    private JPanel createBrand() {
        brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 22));
        brand.setOpaque(false);
        brand.setBorder(BorderFactory.createEmptyBorder(2, 18, 12, 18));
        JLabel icon = new JLabel(IconFactory.hospital(34, Color.WHITE));
        brandName = new JLabel("<html><b>VitraCare</b><br><span style='color:#9fb1cf'>Hospital Suite</span></html>");
        brandName.setForeground(Color.WHITE);
        brandName.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        brand.add(icon);
        brand.add(brandName);
        return brand;
    }

    private JPanel createNavigation() {
        JPanel nav = new JPanel(new GridLayout(8, 1, 0, 4));
        nav.setOpaque(false);
        nav.setBorder(BorderFactory.createEmptyBorder(18, 14, 18, 14));
        addItem(nav, "dashboard", "Dashboard", IconFactory.grid(18, new Color(184, 198, 224)));
        addItem(nav, "patients", "Patients", IconFactory.users(18, new Color(184, 198, 224)));
        addItem(nav, "doctors", "Doctors", IconFactory.doctors(18, new Color(184, 198, 224)));
        addItem(nav, "appointments", "Appointments", IconFactory.calendar(18, new Color(184, 198, 224)));
        addItem(nav, "records", "Medical Records", IconFactory.records(18, new Color(184, 198, 224)));
        addItem(nav, "billing", "Billing & Payments", IconFactory.billing(18, new Color(184, 198, 224)));
        addItem(nav, "settings", "Settings", IconFactory.settings(18, new Color(184, 198, 224)));
        setActive("dashboard");
        return nav;
    }

    private void addItem(JPanel nav, String id, String title, Icon icon) {
        JPanel item = new JPanel(new BorderLayout());
        item.setOpaque(false);
        item.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        item.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 10));
        JLabel label = new JLabel(title, icon, SwingConstants.LEFT);
        label.setIconTextGap(14);
        label.setForeground(new Color(184, 198, 224));
        label.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        item.add(label);
        MouseAdapter itemActions = new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                setActive(id);
                controller.navigate(id);
            }
            @Override public void mouseEntered(MouseEvent e) {
                if (!id.equals(controller.activeId())) {
                    item.setOpaque(true);
                    item.setBackground(UITheme.NAVY_2);
                }
            }
            @Override public void mouseExited(MouseEvent e) {
                if (!id.equals(controller.activeId())) {
                    item.setOpaque(false);
                    item.repaint();
                }
            }
        };
        item.addMouseListener(itemActions);
        label.addMouseListener(itemActions);
        items.put(id, item);
        itemLabels.put(id, label);
        item.setToolTipText(title);
        nav.add(item);
    }

    private JPanel createLogout() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(8, 14, 22, 14));
        logoutItem = new JPanel(new BorderLayout());
        logoutItem.setOpaque(false);
        logoutItem.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logoutItem.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 10));
        logoutLabel = new JLabel("Logout", IconFactory.logout(18, new Color(184, 198, 224)), SwingConstants.LEFT);
        logoutLabel.setIconTextGap(14);
        logoutLabel.setForeground(new Color(184, 198, 224));
        logoutLabel.setFont(UITheme.FONT_REGULAR);
        logoutItem.add(logoutLabel);
        logoutItem.setToolTipText("Logout");
        MouseAdapter logoutActions = new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { logoutAction.run(); }
            @Override public void mouseEntered(MouseEvent e) {
                logoutItem.setOpaque(true);
                logoutItem.setBackground(UITheme.NAVY_2);
            }
            @Override public void mouseExited(MouseEvent e) { logoutItem.setOpaque(false); }
        };
        logoutItem.addMouseListener(logoutActions);
        logoutLabel.addMouseListener(logoutActions);
        panel.add(logoutItem, BorderLayout.CENTER);
        return panel;
    }

    public void toggleCollapsed() {
        collapsed = !collapsed;
        if (widthAnimation != null && widthAnimation.isRunning()) widthAnimation.stop();
        int startWidth = getWidth() > 0 ? getWidth() : getPreferredSize().width;
        int targetWidth = collapsed ? 72 : 252;
        updateCollapsedContent();
        long startTime = System.nanoTime();
        widthAnimation = new Timer(15, (ActionEvent event) -> {
            double progress = Math.min(1.0, (System.nanoTime() - startTime) / 180_000_000.0);
            double eased = 1.0 - Math.pow(1.0 - progress, 3.0);
            int width = (int) Math.round(startWidth + (targetWidth - startWidth) * eased);
            setPreferredSize(new Dimension(width, 720));
            if (getParent() != null) getParent().revalidate();
            repaint();
            if (progress >= 1.0) widthAnimation.stop();
        });
        widthAnimation.start();
    }

    private void updateCollapsedContent() {
        ((FlowLayout) brand.getLayout()).setAlignment(collapsed ? FlowLayout.CENTER : FlowLayout.LEFT);
        brand.setBorder(BorderFactory.createEmptyBorder(2, collapsed ? 4 : 18, 12, collapsed ? 4 : 18));
        brandName.setVisible(!collapsed);
        for (Map.Entry<String, JLabel> entry : itemLabels.entrySet()) {
            JLabel label = entry.getValue();
            label.setText(collapsed ? "" : navigationTitle(entry.getKey()));
            label.setHorizontalAlignment(collapsed ? SwingConstants.CENTER : SwingConstants.LEFT);
            label.setIconTextGap(collapsed ? 0 : 14);
            JPanel item = items.get(entry.getKey());
            item.setBorder(BorderFactory.createEmptyBorder(9, collapsed ? 20 : 14, 9, collapsed ? 20 : 10));
        }
        logoutLabel.setText(collapsed ? "" : "Logout");
        logoutLabel.setHorizontalAlignment(collapsed ? SwingConstants.CENTER : SwingConstants.LEFT);
        logoutLabel.setIconTextGap(collapsed ? 0 : 14);
        logoutItem.setBorder(BorderFactory.createEmptyBorder(12, collapsed ? 20 : 14,
                12, collapsed ? 20 : 10));
    }

    private String navigationTitle(String id) {
        return switch (id) {
            case "dashboard" -> "Dashboard";
            case "patients" -> "Patients";
            case "doctors" -> "Doctors";
            case "appointments" -> "Appointments";
            case "records" -> "Medical Records";
            case "billing" -> "Billing & Payments";
            case "settings" -> "Settings";
            default -> id;
        };
    }

    public void setActive(String id) {
        for (Map.Entry<String, JPanel> entry : items.entrySet()) {
            JPanel item = entry.getValue();
            boolean active = entry.getKey().equals(id);
            item.setOpaque(active);
            item.setBackground(active ? UITheme.BLUE : UITheme.NAVY);
        }
        revalidate();
        repaint();
    }
}
