package com.hospital.hms.ui.dashboard;

import com.hospital.hms.ui.theme.UITheme;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;
import javax.swing.Timer;

public final class BarChart extends JPanel {
    private int[] values;
    private final Color color;
    private Timer animation;

    public BarChart(int[] values, Color color) {
        this.values = values.clone();
        this.color = color;
        setOpaque(false);
    }

    public void setValues(int[] values) {
        int[] from = this.values.clone();
        int[] target = values.clone();
        if (animation != null && animation.isRunning()) animation.stop();
        int[] frame = {0};
        animation = new Timer(20, e -> {
            frame[0]++;
            double progress = Math.min(1.0, frame[0] / 8.0);
            this.values = new int[target.length];
            for (int i = 0; i < target.length; i++) {
                this.values[i] = (int) Math.round(from[i] + (target[i] - from[i]) * progress);
            }
            repaint();
            if (progress >= 1.0) animation.stop();
        });
        animation.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int width = getWidth();
        int height = getHeight();
        int left = 8;
        int bottom = height - 18;
        int top = 12;
        g2.setColor(UITheme.BORDER);
        g2.setStroke(new BasicStroke(1));
        for (int i = 0; i <= 3; i++) {
            int y = top + i * (bottom - top) / 3;
            g2.drawLine(left, y, width - 8, y);
        }
        int gap = 10;
        int barWidth = Math.max(8, (width - left - 8 - gap * (values.length - 1)) / values.length);
        int max = 1;
        for (int value : values) max = Math.max(max, value);
        for (int i = 0; i < values.length; i++) {
            int barHeight = (int) ((double) values[i] / max * (bottom - top));
            int x = left + i * (barWidth + gap);
            g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 210));
            g2.fillRoundRect(x, bottom - barHeight, barWidth, barHeight, 6, 6);
        }
        g2.dispose();
    }
}
