package com.hospital.hms.ui.components;

import com.hospital.hms.ui.theme.UITheme;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.Timer;
import javax.swing.JButton;
import javax.swing.border.EmptyBorder;

public class ModernButton extends JButton {
    private final Color normal;
    private final Color hover;
    private final int radius;
    private Color current;
    private Timer transition;

    public ModernButton(String text, Color normal, Color hover, int radius) {
        super(text);
        this.normal = normal;
        this.hover = hover;
        this.radius = radius;
        this.current = normal;
        setForeground(Color.WHITE);
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(new EmptyBorder(10, 18, 10, 18));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { animateTo(hover); }
            @Override public void mouseExited(MouseEvent e) { animateTo(normal); }
            @Override public void mousePressed(MouseEvent e) { setCurrent(normal.darker()); }
            @Override public void mouseReleased(MouseEvent e) {
                animateTo(contains(e.getPoint()) ? hover : normal);
            }
        });
    }

    public static ModernButton secondary(String text) {
        ModernButton button = new ModernButton(text, Color.WHITE, UITheme.SURFACE_ALT, 8);
        button.setForeground(UITheme.TEXT);
        button.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(UITheme.BORDER),
                new EmptyBorder(7, 12, 7, 12)));
        return button;
    }

    private void animateTo(Color target) {
        if (transition != null && transition.isRunning()) transition.stop();
        Color start = current;
        transition = new Timer(15, null);
        final int[] step = {0};
        transition.addActionListener(e -> {
            step[0]++;
            float ratio = Math.min(1f, step[0] / 8f);
            setCurrent(new Color(
                    (int) (start.getRed() + (target.getRed() - start.getRed()) * ratio),
                    (int) (start.getGreen() + (target.getGreen() - start.getGreen()) * ratio),
                    (int) (start.getBlue() + (target.getBlue() - start.getBlue()) * ratio)));
            if (ratio >= 1f) transition.stop();
        });
        transition.start();
    }

    private void setCurrent(Color color) {
        current = color;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(isEnabled() ? current : new Color(203, 210, 222));
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
        g2.dispose();
        super.paintComponent(g);
    }
}
