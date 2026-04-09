package com.urbansonic.ui;

import javax.swing.*;
import java.awt.*;
import java.util.LinkedList;

/**
 * WaveformPanel — Scrolling bar-graph waveform that shows real-time dB history.
 * Bars are color-coded by dB level.
 */
public class WaveformPanel extends JPanel {

    private static final int MAX_BARS   = 120;
    private static final double MAX_DB  = 100.0;
    private final LinkedList<Double> dbHistory = new LinkedList<>();

    public WaveformPanel() {
        setPreferredSize(new Dimension(600, 90));
        setOpaque(false);
    }

    public synchronized void addSample(double db) {
        dbHistory.addLast(db);
        if (dbHistory.size() > MAX_BARS) dbHistory.removeFirst();
        repaint();
    }

    public synchronized void clear() {
        dbHistory.clear();
        repaint();
    }

    @Override
    protected synchronized void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth(), h = getHeight();

        // Background
        g2.setColor(new Color(8, 18, 30));
        g2.fillRoundRect(0, 0, w, h, 12, 12);

        // Grid lines
        g2.setStroke(new BasicStroke(1));
        g2.setColor(new Color(30, 55, 80));
        for (int i = 1; i < 4; i++) {
            int y = (int) (h * i / 4.0);
            g2.drawLine(10, y, w - 10, y);
        }

        if (dbHistory.isEmpty()) {
            g2.setColor(new Color(60, 90, 120));
            g2.setFont(new Font("Courier New", Font.PLAIN, 12));
            g2.drawString("Waiting for audio...", w / 2 - 70, h / 2 + 4);
            g2.dispose();
            return;
        }

        // Bars
        int barCount = dbHistory.size();
        float barW = Math.max(1f, (float)(w - 20) / MAX_BARS);
        int i = 0;
        for (double db : dbHistory) {
            float fraction = (float) Math.min(db / MAX_DB, 1.0);
            int barH = Math.max(2, (int) (fraction * (h - 10)));
            int x = 10 + (int)(i * barW);
            int y = h - barH - 2;

            Color c = colorForDb(db);
            // Glow effect
            g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 60));
            g2.fillRect(x, y - 2, Math.max(1, (int)barW - 1), barH + 2);
            // Main bar
            g2.setColor(c);
            g2.fillRect(x, y, Math.max(1, (int)barW - 1), barH);
            i++;
        }

        g2.dispose();
    }

    private Color colorForDb(double db) {
        if (db < 55) return new Color(34, 197, 94);
        if (db < 70) return new Color(250, 204, 21);
        if (db < 85) return new Color(249, 115, 22);
        return new Color(239, 68, 68);
    }
}
