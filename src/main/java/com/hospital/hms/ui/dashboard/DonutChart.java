package com.hospital.hms.ui.dashboard;

import com.hospital.hms.ui.theme.UITheme;
import com.hospital.hms.model.AppointmentStatus;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.EnumMap;
import java.util.Map;
import javax.swing.JPanel;

public final class DonutChart extends JPanel {
    private Map<AppointmentStatus, Integer> counts = new EnumMap<>(AppointmentStatus.class);

    public DonutChart() {
        setPreferredSize(new Dimension(220, 130));
        setOpaque(false);
    }

    public void setCounts(Map<AppointmentStatus, Integer> counts) {
        this.counts = new EnumMap<>(counts);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setStroke(new BasicStroke(18, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        int size = 110;
        int x = 16;
        int y = (getHeight() - size) / 2;
        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        Color[] colors = {UITheme.BLUE, UITheme.SUCCESS, new Color(150, 158, 174), UITheme.WARNING};
        AppointmentStatus[] statuses = AppointmentStatus.values();
        int startAngle = 90;
        if (total == 0) {
            g2.setColor(new Color(232, 239, 255));
            g2.drawArc(x, y, size, size, 0, 360);
        } else {
            for (int i = 0; i < statuses.length; i++) {
                int count = counts.getOrDefault(statuses[i], 0);
                if (count == 0) continue;
                int arc = (int) Math.round(360.0 * count / total);
                g2.setColor(colors[i]);
                g2.drawArc(x, y, size, size, startAngle, -arc);
                startAngle -= arc;
            }
        }

        g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
        g2.setColor(UITheme.TEXT);
        g2.drawString(total + " Total", 140, 42);
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        g2.setColor(UITheme.MUTED);
        g2.drawString("Scheduled " + counts.getOrDefault(AppointmentStatus.SCHEDULED, 0), 140, 60);
        g2.drawString("Completed " + counts.getOrDefault(AppointmentStatus.COMPLETED, 0), 140, 76);
        g2.drawString("Pending " + counts.getOrDefault(AppointmentStatus.PENDING, 0), 140, 92);
        g2.drawString("Cancelled " + counts.getOrDefault(AppointmentStatus.CANCELLED, 0), 140, 108);
        g2.dispose();
    }
}
