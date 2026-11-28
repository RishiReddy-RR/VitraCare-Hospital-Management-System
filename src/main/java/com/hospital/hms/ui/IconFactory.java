package com.hospital.hms.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.Icon;
import javax.swing.ImageIcon;

public final class IconFactory {
    private IconFactory() {}

    public static Icon plus(int size, Color color) {
        return drawable(size, color, (g, s) -> {
            g.setStroke(new BasicStroke(Math.max(2f, s / 8f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(s / 2, s / 4, s / 2, s * 3 / 4);
            g.drawLine(s / 4, s / 2, s * 3 / 4, s / 2);
        });
    }

    public static Icon hospital(int size, Color color) {
        return drawable(size, color, (g, s) -> {
            g.setStroke(new BasicStroke(Math.max(1.5f, s / 12f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int m = s / 5;
            g.drawRoundRect(m, s / 3, s - 2 * m, s * 2 / 3 - m, s / 8, s / 8);
            g.drawLine(s / 2, s / 3, s / 2, s - m);
            g.drawLine(m, s * 2 / 3, s - m, s * 2 / 3);
            g.fillRect(s / 2 - s / 12, s / 5, s / 6, s / 3);
        });
    }

    public static Icon grid(int size, Color color) { return lineIcon(size, color, "grid"); }
    public static Icon users(int size, Color color) { return lineIcon(size, color, "users"); }
    public static Icon doctors(int size, Color color) { return lineIcon(size, color, "doctor"); }
    public static Icon calendar(int size, Color color) { return lineIcon(size, color, "calendar"); }
    public static Icon records(int size, Color color) { return lineIcon(size, color, "records"); }
    public static Icon billing(int size, Color color) { return lineIcon(size, color, "billing"); }
    public static Icon settings(int size, Color color) { return lineIcon(size, color, "settings"); }
    public static Icon logout(int size, Color color) { return lineIcon(size, color, "logout"); }
    public static Icon search(int size, Color color) { return lineIcon(size, color, "search"); }
    public static Icon bell(int size, Color color) { return lineIcon(size, color, "bell"); }
    public static Icon menu(int size, Color color) { return lineIcon(size, color, "menu"); }

    private static Icon lineIcon(int size, Color color, String type) {
        return drawable(size, color, (g, s) -> {
            g.setStroke(new BasicStroke(Math.max(1.5f, s / 13f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (type) {
                case "grid" -> {
                    int q = s / 4;
                    g.drawRect(q, q, q * 2, q * 2);
                    g.drawLine(s / 2, q, s / 2, q * 3);
                    g.drawLine(q, s / 2, q * 3, s / 2);
                }
                case "users", "doctor" -> {
                    g.drawOval(s / 3, s / 5, s / 3, s / 3);
                    g.drawArc(s / 5, s / 2, s * 3 / 5, s / 3, 180, 180);
                    if ("doctor".equals(type)) g.drawLine(s / 2, s * 3 / 5, s / 2, s * 4 / 5);
                }
                case "calendar" -> {
                    g.drawRoundRect(s / 5, s / 4, s * 3 / 5, s * 3 / 5, s / 10, s / 10);
                    g.drawLine(s / 5, s / 2, s * 4 / 5, s / 2);
                    g.drawLine(s / 3, s / 6, s / 3, s * 2 / 5);
                    g.drawLine(s * 2 / 3, s / 6, s * 2 / 3, s * 2 / 5);
                }
                case "records" -> {
                    g.drawRect(s / 4, s / 5, s / 2, s * 3 / 5);
                    g.drawLine(s * 2 / 5, s * 2 / 5, s * 3 / 5, s * 2 / 5);
                    g.drawLine(s * 2 / 5, s * 3 / 5, s * 3 / 5, s * 3 / 5);
                }
                case "billing" -> {
                    g.drawRect(s / 4, s / 5, s / 2, s * 3 / 5);
                    g.drawLine(s * 2 / 5, s * 2 / 5, s * 3 / 5, s * 2 / 5);
                    g.drawLine(s / 2, s * 2 / 5, s / 2, s * 4 / 5);
                }
                case "settings" -> {
                    g.drawOval(s / 3, s / 3, s / 3, s / 3);
                    g.drawOval(s / 5, s / 5, s * 3 / 5, s * 3 / 5);
                }
                case "logout" -> {
                    g.drawRect(s / 4, s / 4, s * 2 / 5, s / 2);
                    g.drawLine(s * 3 / 5, s / 2, s * 4 / 5, s / 2);
                    g.drawLine(s * 7 / 10, s * 2 / 5, s * 4 / 5, s / 2);
                    g.drawLine(s * 7 / 10, s * 3 / 5, s * 4 / 5, s / 2);
                }
                case "search" -> {
                    g.drawOval(s / 5, s / 5, s * 2 / 5, s * 2 / 5);
                    g.drawLine(s * 11 / 20, s * 11 / 20, s * 4 / 5, s * 4 / 5);
                }
                case "bell" -> {
                    g.drawArc(s / 4, s / 5, s / 2, s * 3 / 5, 20, 140);
                    g.drawLine(s / 4, s * 3 / 5, s * 3 / 4, s * 3 / 5);
                    g.drawLine(s / 2, s * 7 / 10, s / 2, s * 4 / 5);
                }
                case "menu" -> {
                    g.drawLine(s / 5, s / 3, s * 4 / 5, s / 3);
                    g.drawLine(s / 5, s / 2, s * 4 / 5, s / 2);
                    g.drawLine(s / 5, s * 2 / 3, s * 4 / 5, s * 2 / 3);
                }
            }
        });
    }

    private interface Painter {
        void paint(Graphics2D g, int size);
    }

    private static Icon drawable(int size, Color color, Painter painter) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(color);
        painter.paint(g, size);
        g.dispose();
        return new ImageIcon(image);
    }
}
