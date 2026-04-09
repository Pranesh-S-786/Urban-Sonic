package com.urbansonic.ui;

import com.urbansonic.model.Zone.PollutionLevel;
import com.urbansonic.service.AudioAnalyzer;
import com.urbansonic.service.LiveMicMonitor;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import com.urbansonic.util.ReportExporter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * LiveMonitorPanel — real-time microphone monitoring.
 *
 * Buttons:
 *   START / STOP  — begins or ends mic capture
 *   RESET         — clears all session data
 *   SHOW REPORT   — modal dialog with full session stats + sparkline
 *
 * Session stats: current dB, avg, peak (with timestamp), min.
 * Most-peaceful period: 10%-window with lowest average.
 */
public class LiveMonitorPanel extends JPanel {

    // ── UI ────────────────────────────────────────────────────────────────────
    private final DecibelMeter  meter;
    private final WaveformPanel waveform;
    private final JLabel currentDbLbl, avgDbLbl, peakDbLbl, minDbLbl;
    private final JLabel levelBadge, recommendationLbl, statusDot;
    private final JButton startStopBtn, resetBtn, showReportBtn;

    // ── State ─────────────────────────────────────────────────────────────────
    private LiveMicMonitor monitor;
    private boolean monitoring = false;

    private double peakDb = 0, minDb = 999, sumDb = 0;
    private int    sampleCount = 0;
    private String peakTime  = null;
    private String startTime = null;

    private static class Sample {
        final String time; final double db;
        Sample(String t, double d) { time = t; db = d; }
    }
    private final List<Sample> sessionHistory = new ArrayList<>();

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    // ── Colours ───────────────────────────────────────────────────────────────
    private static final Color BG         = new Color(6,  14, 26);
    private static final Color CARD       = new Color(10, 22, 40);
    private static final Color BORDER_COL = new Color(25, 55, 90);
    private static final Color ACCENT     = new Color(0, 190, 240);

    // ─────────────────────────────────────────────────────────────────────────
    public LiveMonitorPanel() {
        setLayout(new BorderLayout(0, 0));
        setBackground(BG);

        // Top bar
        JPanel topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setBackground(new Color(8, 18, 34));
        topBar.setBorder(new EmptyBorder(14, 22, 14, 22));

        JLabel title = new JLabel("\u2B24  LIVE NOISE MONITOR");
        title.setFont(new Font("Courier New", Font.BOLD, 16));
        title.setForeground(ACCENT);

        statusDot = new JLabel("\u25CF INACTIVE");
        statusDot.setFont(new Font("Courier New", Font.BOLD, 12));
        statusDot.setForeground(new Color(60, 90, 130));

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRow.setOpaque(false);

        startStopBtn  = makeButton("START MONITORING", new Color(0, 100, 60));
        resetBtn      = makeButton("RESET",            new Color(120, 60, 0));
        showReportBtn = makeButton("SHOW REPORT",      new Color(0,  70, 140));

        resetBtn.setEnabled(false);
        showReportBtn.setEnabled(false);

        startStopBtn.addActionListener(e  -> toggleMonitoring());
        resetBtn.addActionListener(e      -> resetSession());
        showReportBtn.addActionListener(e -> showSessionReport());

        btnRow.add(startStopBtn);
        btnRow.add(resetBtn);
        btnRow.add(showReportBtn);

        topBar.add(title,     BorderLayout.WEST);
        topBar.add(statusDot, BorderLayout.CENTER);
        topBar.add(btnRow,    BorderLayout.EAST);

        // Centre: gauge + stats card
        JPanel center = new JPanel(new GridBagLayout());
        center.setBackground(BG);
        center.setBorder(new EmptyBorder(20, 22, 10, 22));
        GridBagConstraints gc = new GridBagConstraints();

        meter = new DecibelMeter();
        meter.setPreferredSize(new Dimension(300, 200));

        JPanel statsCard = makeCard();
        statsCard.setLayout(new GridLayout(4, 1, 0, 10));
        statsCard.setBorder(new EmptyBorder(16, 20, 16, 20));

        currentDbLbl = makeStatLabel("CURRENT",     "\u2014");
        avgDbLbl     = makeStatLabel("SESSION AVG", "\u2014");
        peakDbLbl    = makeStatLabel("PEAK",        "\u2014");
        minDbLbl     = makeStatLabel("SESSION MIN", "\u2014");

        statsCard.add(currentDbLbl);
        statsCard.add(avgDbLbl);
        statsCard.add(peakDbLbl);
        statsCard.add(minDbLbl);

        gc.fill = GridBagConstraints.BOTH;
        gc.weightx = 1; gc.weighty = 1; gc.gridx = 0; gc.gridy = 0;
        gc.insets = new Insets(0, 0, 0, 16);
        center.add(meter, gc);
        gc.gridx = 1; gc.weightx = 1.2; gc.insets = new Insets(0,0,0,0);
        center.add(statsCard, gc);

        // Level badge + recommendation
        JPanel badgePanel = new JPanel(new BorderLayout(12, 8));
        badgePanel.setBackground(BG);
        badgePanel.setBorder(new EmptyBorder(0, 22, 12, 22));

        levelBadge = new JLabel("\u25CF WAITING FOR INPUT");
        levelBadge.setFont(new Font("Courier New", Font.BOLD, 18));
        levelBadge.setForeground(new Color(60, 90, 130));
        levelBadge.setHorizontalAlignment(SwingConstants.CENTER);

        recommendationLbl = new JLabel("Start monitoring to get real-time recommendations.");
        recommendationLbl.setFont(new Font("Segoe UI", Font.ITALIC, 13));
        recommendationLbl.setForeground(new Color(80, 115, 160));
        recommendationLbl.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel recCard = makeCard();
        recCard.setLayout(new BorderLayout(0, 8));
        recCard.setBorder(new EmptyBorder(14, 18, 14, 18));
        recCard.add(levelBadge,        BorderLayout.NORTH);
        recCard.add(recommendationLbl, BorderLayout.CENTER);
        badgePanel.add(recCard, BorderLayout.CENTER);

        // Waveform
        waveform = new WaveformPanel();
        JPanel wavePanel = new JPanel(new BorderLayout());
        wavePanel.setBackground(BG);
        wavePanel.setBorder(new EmptyBorder(0, 22, 20, 22));
        JLabel waveLbl = new JLabel("REAL-TIME WAVEFORM");
        waveLbl.setFont(new Font("Courier New", Font.PLAIN, 10));
        waveLbl.setForeground(new Color(50, 90, 130));
        waveLbl.setBorder(new EmptyBorder(0, 0, 6, 0));
        wavePanel.add(waveLbl,  BorderLayout.NORTH);
        wavePanel.add(waveform, BorderLayout.CENTER);

        JPanel main = new JPanel(new BorderLayout(0, 0));
        main.setBackground(BG);
        main.add(center,     BorderLayout.CENTER);
        main.add(badgePanel, BorderLayout.SOUTH);

        add(topBar,    BorderLayout.NORTH);
        add(main,      BorderLayout.CENTER);
        add(wavePanel, BorderLayout.SOUTH);
    }

    // ── Monitoring control ────────────────────────────────────────────────────
    private void toggleMonitoring() {
        if (!monitoring) startMonitoring(); else stopMonitoring();
    }

    private void startMonitoring() {
        monitor = new LiveMicMonitor(db -> SwingUtilities.invokeLater(() -> onNewSample(db)));
        try {
            monitor.start();
            monitoring = true;
            startTime  = LocalTime.now().format(TIME_FMT);
            startStopBtn.setText("STOP MONITORING");
            startStopBtn.putClientProperty("bg", new Color(140, 20, 20));
            startStopBtn.repaint();
            statusDot.setText("\u25CF LIVE");
            statusDot.setForeground(new Color(34, 197, 94));
            resetBtn.setEnabled(true);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                "Could not access microphone:\n" + ex.getMessage(),
                "Microphone Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void stopMonitoring() {
        if (monitor != null) monitor.stop();
        monitoring = false;
        startStopBtn.setText("START MONITORING");
        startStopBtn.putClientProperty("bg", new Color(0, 100, 60));
        startStopBtn.repaint();
        statusDot.setText("\u25CF INACTIVE");
        statusDot.setForeground(new Color(60, 90, 130));
        if (!sessionHistory.isEmpty()) showReportBtn.setEnabled(true);
    }

    // ── Per-sample update ─────────────────────────────────────────────────────
    private void onNewSample(double db) {
        String now = LocalTime.now().format(TIME_FMT);
        sessionHistory.add(new Sample(now, db));

        sampleCount++;
        sumDb += db;
        if (db > peakDb)       { peakDb = db; peakTime = now; }
        if (db < minDb && db > 0) minDb = db;

        meter.setDecibels(db);
        waveform.addSample(db);

        PollutionLevel level = AudioAnalyzer.classifyLevel(db);
        Color c = Color.decode(level.getColor());

        currentDbLbl.setText(statHtml("CURRENT",
            String.format("%.1f dB", db), hex(c)));
        avgDbLbl.setText(statHtml("SESSION AVG",
            String.format("%.1f dB", sumDb / sampleCount), "#aaaaaa"));
        peakDbLbl.setText(statHtml("PEAK  @ " + (peakTime != null ? peakTime : "--"),
            String.format("%.1f dB", peakDb), "#ff6666"));
        minDbLbl.setText(statHtml("SESSION MIN",
            String.format("%.1f dB", minDb < 999 ? minDb : 0), "#66ddaa"));

        levelBadge.setText("\u25CF " + level.getLabel().toUpperCase()
            + "  (" + String.format("%.1f", db) + " dB)");
        levelBadge.setForeground(c);

        String rec;
        switch (level) {
            case SAFE:     rec = "Noise is within safe limits. Environment is comfortable."; break;
            case MODERATE: rec = "Elevated noise. Consider reducing nearby sound sources."; break;
            case HIGH:     rec = "High noise level! Prolonged exposure may cause hearing stress."; break;
            default:       rec = "CRITICAL NOISE! Risk of immediate hearing damage."; break;
        }
        recommendationLbl.setText(rec);
        recommendationLbl.setForeground(c.darker());
    }

    // ── Reset ─────────────────────────────────────────────────────────────────
    private void resetSession() {
        peakDb = 0; minDb = 999; sumDb = 0; sampleCount = 0;
        peakTime = null;
        startTime = LocalTime.now().format(TIME_FMT);
        sessionHistory.clear();
        waveform.clear();
        showReportBtn.setEnabled(false);
        currentDbLbl.setText(statHtml("CURRENT",     "\u2014", "#607080"));
        avgDbLbl.setText(statHtml("SESSION AVG",     "\u2014", "#607080"));
        peakDbLbl.setText(statHtml("PEAK",           "\u2014", "#607080"));
        minDbLbl.setText(statHtml("SESSION MIN",     "\u2014", "#607080"));
        levelBadge.setText("\u25CF WAITING FOR INPUT");
        levelBadge.setForeground(new Color(60, 90, 130));
        recommendationLbl.setText("Start monitoring to get real-time recommendations.");
        recommendationLbl.setForeground(new Color(80, 115, 160));
        meter.setDecibels(0);
    }

    // ── Session report dialog ─────────────────────────────────────────────────
    private void showSessionReport() {
        if (sessionHistory.isEmpty()) return;

        // Most-peaceful window (10% of session)
        String peacefulStart = "--", peacefulEnd = "--";
        double lowestAvg = Double.MAX_VALUE;
        int winSize = Math.max(1, sessionHistory.size() / 10);
        for (int i = 0; i <= sessionHistory.size() - winSize; i++) {
            double s = 0;
            for (int j = i; j < i + winSize; j++) s += sessionHistory.get(j).db;
            double avg = s / winSize;
            if (avg < lowestAvg) {
                lowestAvg     = avg;
                peacefulStart = sessionHistory.get(i).time;
                peacefulEnd   = sessionHistory.get(i + winSize - 1).time;
            }
        }

        double sessionAvg    = sumDb / Math.max(sampleCount, 1);
        PollutionLevel overall = AudioAnalyzer.classifyLevel(sessionAvg);

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(new Color(8, 18, 34));
        panel.setBorder(new EmptyBorder(16, 20, 16, 20));
        panel.setPreferredSize(new Dimension(520, 460));

        panel.add(reportRow("Session Start",       startTime != null ? startTime : "--"));
        panel.add(reportRow("Session End",         LocalTime.now().format(TIME_FMT)));
        panel.add(reportRow("Total Samples",       String.valueOf(sampleCount)));
        panel.add(reportDivider());
        panel.add(reportRow("Session Average",     String.format("%.1f dB", sessionAvg)));
        panel.add(reportRow("Peak Level",          String.format("%.1f dB", peakDb)));
        panel.add(reportRow("Peak Time",           peakTime != null ? peakTime : "--"));
        panel.add(reportRow("Minimum Level",       String.format("%.1f dB", minDb < 999 ? minDb : 0)));
        panel.add(reportDivider());
        panel.add(reportRow("Most Peaceful Period", peacefulStart + "  \u2192  " + peacefulEnd));
        panel.add(reportRow("Avg in Peaceful Period", String.format("%.1f dB", lowestAvg)));
        panel.add(reportDivider());
        panel.add(reportRow("Overall Status",       overall.getLabel().toUpperCase()));

        // Full-session sparkline
        double[] hist = sessionHistory.stream().mapToDouble(s -> s.db).toArray();
        SessionSparkline spark = new SessionSparkline(hist);
        spark.setPreferredSize(new Dimension(480, 70));
        spark.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        spark.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sparkLbl = new JLabel("FULL SESSION GRAPH");
        sparkLbl.setFont(new Font("Courier New", Font.PLAIN, 9));
        sparkLbl.setForeground(new Color(50, 90, 130));
        sparkLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(Box.createVerticalStrut(10));
        panel.add(sparkLbl);
        panel.add(Box.createVerticalStrut(4));
        panel.add(spark);

        JScrollPane scroll = new JScrollPane(panel);
        scroll.setBorder(null);
        scroll.setBackground(new Color(8, 18, 34));
        scroll.getViewport().setBackground(new Color(8, 18, 34));
        scroll.setPreferredSize(new Dimension(540, 460));

        UIManager.put("OptionPane.background", new Color(6, 14, 26));
        UIManager.put("Panel.background",      new Color(6, 14, 26));
        final String finalPeacefulStart = peacefulStart;
final String finalPeacefulEnd   = peacefulEnd;
final double finalLowestAvg     = lowestAvg;
        JButton exportBtn = makeButton("EXPORT TO FILE", new Color(0, 80, 130));
exportBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
exportBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
exportBtn.addActionListener(ev -> {
    JFileChooser fc = new JFileChooser();
    String defaultName = "LiveSession_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".txt";
    fc.setSelectedFile(new java.io.File(defaultName));
    if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
        try {
            String path = fc.getSelectedFile().getAbsolutePath();
            try (java.io.BufferedWriter bw = new java.io.BufferedWriter(new java.io.FileWriter(path))) {
                bw.write("==========================================================\n");
                bw.write("          LIVE NOISE MONITOR — SESSION REPORT\n");
                bw.write("==========================================================\n");
                bw.write(String.format("  Session Start  : %s%n", startTime != null ? startTime : "--"));
                bw.write(String.format("  Session End    : %s%n", LocalTime.now().format(TIME_FMT)));
                bw.write(String.format("  Total Samples  : %d%n", sampleCount));
                bw.write("----------------------------------------------------------\n");
                bw.write(String.format("  Session Avg    : %.1f dB%n", sumDb / Math.max(sampleCount, 1)));
                bw.write(String.format("  Peak Level     : %.1f dB%n", peakDb));
                bw.write(String.format("  Peak Time      : %s%n", peakTime != null ? peakTime : "--"));
                bw.write(String.format("  Minimum Level  : %.1f dB%n", minDb < 999 ? minDb : 0));
                bw.write("----------------------------------------------------------\n");
                bw.write(String.format("  Peaceful Period: %s  ->  %s%n", finalPeacefulStart, finalPeacefulEnd));
bw.write(String.format("  Peaceful Avg   : %.1f dB%n", finalLowestAvg));
                bw.write("----------------------------------------------------------\n");
                bw.write(String.format("  Overall Status : %s%n", overall.getLabel().toUpperCase()));
                bw.write("==========================================================\n");
            }
            JOptionPane.showMessageDialog(this, "Exported to:\n" + path, "Export Successful", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Export failed:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
});

panel.add(Box.createVerticalStrut(12));
panel.add(exportBtn);

JOptionPane.showMessageDialog(this, scroll, "Live Session Report", JOptionPane.PLAIN_MESSAGE);
    }

    private JPanel reportRow(String label, String value) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        row.setBorder(new EmptyBorder(3, 0, 3, 0));
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Courier New", Font.PLAIN, 12));
        lbl.setForeground(new Color(70, 110, 160));
        JLabel val = new JLabel(value);
        val.setFont(new Font("Courier New", Font.BOLD, 13));
        val.setForeground(new Color(180, 215, 255));
        row.add(lbl, BorderLayout.WEST);
        row.add(val, BorderLayout.EAST);
        return row;
    }

    private JSeparator reportDivider() {
        JSeparator s = new JSeparator();
        s.setForeground(new Color(25, 55, 90));
        s.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return s;
    }

    public void onDeactivate() { if (monitoring) stopMonitoring(); }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private JPanel makeCard() {
        JPanel p = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD);       g2.fillRoundRect(0,0,getWidth(),getHeight(),14,14);
                g2.setColor(BORDER_COL); g2.setStroke(new BasicStroke(1));
                g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,14,14);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        return p;
    }

    private JLabel makeStatLabel(String label, String value) {
        JLabel lbl = new JLabel(statHtml(label, value, "#607080"));
        lbl.setFont(new Font("Courier New", Font.PLAIN, 13));
        return lbl;
    }

    private String statHtml(String label, String value, String color) {
        return String.format(
            "<html><span style='color:#3a5a7a;font-size:10px;'>%s</span><br/>"
            + "<span style='color:%s;font-size:16px;font-weight:bold;'>%s</span></html>",
            label, color, value);
    }

    private JButton makeButton(String text, Color bg) {
        JButton btn = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Object stored = getClientProperty("bg");
                Color base = stored instanceof Color ? (Color) stored : bg;
                Color c = isEnabled() ? (getModel().isPressed() ? base.darker() : base) : new Color(20,30,50);
                g2.setColor(c);
                g2.fillRoundRect(0,0,getWidth(),getHeight(),10,10);
                g2.setColor(new Color(255,255,255,30));
                g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,10,10);
                super.paintComponent(g);
                g2.dispose();
            }
        };
        btn.putClientProperty("bg", bg);
        btn.setFont(new Font("Courier New", Font.BOLD, 12));
        btn.setForeground(Color.WHITE);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(170, 34));
        return btn;
    }

    private static String hex(Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }

    // ── Inner sparkline for session report ────────────────────────────────────
    private static class SessionSparkline extends JPanel {
        private final double[] data;
        SessionSparkline(double[] d) { this.data = d; setOpaque(false); }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            int w = getWidth(), h = getHeight();
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(12, 28, 50));
            g2.fillRoundRect(0, 0, w, h, 8, 8);
            if (data == null || data.length < 2) { g2.dispose(); return; }
            float step = (float) w / data.length;
            int[] xs = new int[data.length], ys = new int[data.length];
            for (int i = 0; i < data.length; i++) {
                xs[i] = (int)(i * step);
                ys[i] = h - 4 - (int)((Math.min(data[i], 100.0) / 100.0) * (h - 8));
            }
            int[] px = new int[data.length+2], py = new int[data.length+2];
            px[0] = 0; py[0] = h;
            for (int i = 0; i < data.length; i++) { px[i+1] = xs[i]; py[i+1] = ys[i]; }
            px[data.length+1] = w; py[data.length+1] = h;
            g2.setColor(new Color(0, 140, 200, 35));
            g2.fillPolygon(px, py, data.length + 2);
            g2.setStroke(new BasicStroke(1.5f));
            for (int i = 1; i < data.length; i++) {
                double db = data[i];
                Color c = db < 55 ? new Color(34,197,94) : db < 70 ? new Color(250,204,21)
                        : db < 85 ? new Color(249,115,22) : new Color(239,68,68);
                g2.setColor(c);
                g2.drawLine(xs[i-1], ys[i-1], xs[i], ys[i]);
            }
            g2.setFont(new Font("Arial", Font.PLAIN, 9));
            g2.setColor(new Color(70, 100, 140));
            g2.drawString("0 dB",    2,     h-2);
            g2.drawString("100 dB",  w-38,  10);
            g2.dispose();
        }
    }
}
