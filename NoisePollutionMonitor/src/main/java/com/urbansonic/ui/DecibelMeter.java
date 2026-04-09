package com.urbansonic.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/**
 * DecibelMeter — Custom Swing component that draws an arc-style gauge
 * showing the current decibel level with color-coded zones.
 */
public class DecibelMeter extends JPanel {

    private double currentDb = 0;
    private double targetDb  = 0;
    private static final double MAX_DB = 100.0;
    private Timer animTimer;

    public DecibelMeter() {
        setPreferredSize(new Dimension(280, 180));
        setOpaque(false);
        // Smooth animation toward target
        animTimer = new Timer(16, e -> {
            currentDb += (targetDb - currentDb) * 0.12;
            repaint();
        });
        animTimer.start();
    }

    public void setDecibels(double db) {
        this.targetDb = Math.min(db, MAX_DB);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth(), h = getHeight();
        int cx = w / 2, cy = h - 30;
        int radius = Math.min(w / 2 - 20, h - 40);

        // Background arc
        g2.setStroke(new BasicStroke(18, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(new Color(40, 50, 65));
        g2.drawArc(cx - radius, cy - radius, radius * 2, radius * 2, 0, 180);

        // Colored arc segments
        drawArcSegment(g2, cx, cy, radius, 0, 60,   new Color(34, 197, 94));   // Safe (green)
        drawArcSegment(g2, cx, cy, radius, 60, 75,  new Color(250, 204, 21));  // Moderate (yellow)
        drawArcSegment(g2, cx, cy, radius, 75, 85,  new Color(249, 115, 22));  // High (orange)
        drawArcSegment(g2, cx, cy, radius, 85, 100, new Color(239, 68, 68));   // Critical (red)

        // Active arc (current level)
        double fraction = Math.min(currentDb / MAX_DB, 1.0);
        int sweepAngle = (int) (fraction * 180);
        Color activeColor = getColorForDb(currentDb);

        g2.setStroke(new BasicStroke(22, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        GradientPaint gp = new GradientPaint(cx - radius, cy, new Color(0,0,0,0), cx + radius, cy, activeColor);
        g2.setPaint(gp);
        g2.drawArc(cx - radius, cy - radius, radius * 2, radius * 2, 180, sweepAngle);

        // Needle
        drawNeedle(g2, cx, cy, radius - 10, fraction);

        // Center circle
        g2.setColor(new Color(20, 30, 45));
        g2.fillOval(cx - 10, cy - 10, 20, 20);
        g2.setColor(activeColor);
        g2.setStroke(new BasicStroke(2));
        g2.drawOval(cx - 10, cy - 10, 20, 20);

        // DB Value text
        g2.setFont(new Font("Courier New", Font.BOLD, 28));
        String dbText = String.format("%.1f", currentDb);
        FontMetrics fm = g2.getFontMetrics();
        int textW = fm.stringWidth(dbText);
        g2.setColor(Color.WHITE);
        g2.drawString(dbText, cx - textW / 2, cy - 20);

        // "dB" label
        g2.setFont(new Font("Courier New", Font.PLAIN, 13));
        g2.setColor(new Color(120, 150, 190));
        g2.drawString("dB SPL", cx - 18, cy - 4);

        // Min/Max labels
        g2.setFont(new Font("Arial", Font.PLAIN, 10));
        g2.setColor(new Color(90, 110, 140));
        g2.drawString("0", cx - radius - 5, cy + 14);
        g2.drawString("100", cx + radius - 14, cy + 14);

        g2.dispose();
    }

    private void drawArcSegment(Graphics2D g2, int cx, int cy, int r, double dbStart, double dbEnd, Color color) {
        int startAngle = (int) (180 + dbStart / MAX_DB * 180);
        int sweepAngle = (int) ((dbEnd - dbStart) / MAX_DB * 180);
        g2.setStroke(new BasicStroke(6, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g2.setColor(color.darker().darker());
        g2.drawArc(cx - r + 14, cy - r + 14, (r - 14) * 2, (r - 14) * 2, startAngle, sweepAngle);
    }

    private void drawNeedle(Graphics2D g2, int cx, int cy, int len, double fraction) {
        double angle = Math.PI - fraction * Math.PI;
        int nx = (int) (cx + len * Math.cos(angle));
        int ny = (int) (cy - len * Math.sin(angle));
        g2.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(Color.WHITE);
        g2.drawLine(cx, cy, nx, ny);
    }

    private Color getColorForDb(double db) {
        if (db < 55) return new Color(34, 197, 94);
        if (db < 70) return new Color(250, 204, 21);
        if (db < 85) return new Color(249, 115, 22);
        return new Color(239, 68, 68);
    }
}
