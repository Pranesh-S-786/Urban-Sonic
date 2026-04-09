package com.urbansonic.ui;

import com.urbansonic.model.NoiseReport;
import com.urbansonic.model.Zone;
import com.urbansonic.service.AudioAnalyzer;
import com.urbansonic.util.DataStore;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * AnalysisPage — Admin-only zone analysis page.
 * Shows 4 zone cards with date picker, WAV upload, avg/peak/peak-time stats,
 * sparkline graph, and a "Generate City Report" button.
 * Saves the report and zone data to DataStore keyed by the selected date.
 */
public class AnalysisPage extends JPanel {

    private final List<Zone>              zones;
    private final List<ZoneAnalysisPanel> zonePanels;
    private final AudioAnalyzer           analyzer;
    private final Consumer<NoiseReport>   onReportReady;

    private final JButton generateBtn;
    private final JLabel  progressLabel;
    private int analyzedCount = 0;

    private static final Color BG     = new Color(6, 14, 26);
    private static final Color ACCENT = new Color(0, 190, 240);

    public AnalysisPage(Consumer<NoiseReport> onReportReady) {
        this.onReportReady = onReportReady;
        this.analyzer      = new AudioAnalyzer();
        this.zonePanels    = new ArrayList<>();

        zones = List.of(
            new Zone("Z1", "Zone A \u2014 Industrial"),
            new Zone("Z2", "Zone B \u2014 Residential"),
            new Zone("Z3", "Zone C \u2014 Commercial"),
            new Zone("Z4", "Zone D \u2014 Greenway")
        );

        setLayout(new BorderLayout(0, 0));
        setBackground(BG);

        // Top bar
        JPanel topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setBackground(new Color(8, 18, 34));
        topBar.setBorder(new EmptyBorder(14, 22, 14, 22));

        JLabel title = new JLabel("\u25C8  ZONE ANALYSIS \u2014 ADMIN");
        title.setFont(new Font("Courier New", Font.BOLD, 16));
        title.setForeground(ACCENT);

        JLabel adminBadge = new JLabel(" ADMIN ");
        adminBadge.setFont(new Font("Courier New", Font.BOLD, 10));
        adminBadge.setForeground(new Color(255, 200, 50));
        adminBadge.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(180, 140, 0), 1, true),
            new EmptyBorder(2, 6, 2, 6)
        ));

        progressLabel = new JLabel("0 / 4 zones analyzed");
        progressLabel.setFont(new Font("Courier New", Font.PLAIN, 12));
        progressLabel.setForeground(new Color(60, 100, 150));

        JPanel rightBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightBar.setOpaque(false);
        rightBar.add(progressLabel);
        rightBar.add(adminBadge);

        topBar.add(title,    BorderLayout.WEST);
        topBar.add(rightBar, BorderLayout.EAST);

        // Zone grid
        JPanel grid = new JPanel(new GridLayout(2, 2, 14, 14));
        grid.setBackground(BG);
        grid.setBorder(new EmptyBorder(20, 22, 16, 22));

        for (Zone z : zones) {
            ZoneAnalysisPanel zp = new ZoneAnalysisPanel(z, analyzer, this::onZoneAnalyzed);
            zonePanels.add(zp);
            grid.add(zp);
        }

        // Bottom bar
        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 22, 14));
        bottomBar.setBackground(BG);

        generateBtn = new JButton("Generate City Report") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = isEnabled()
                    ? (getModel().isPressed() ? new Color(0,110,90) : new Color(0,155,120))
                    : new Color(15,30,50);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(new Color(255,255,255,25));
                g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 12, 12);
                super.paintComponent(g);
                g2.dispose();
            }
        };
        generateBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        generateBtn.setForeground(Color.WHITE);
        generateBtn.setContentAreaFilled(false);
        generateBtn.setBorderPainted(false);
        generateBtn.setFocusPainted(false);
        generateBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        generateBtn.setPreferredSize(new Dimension(220, 42));
        generateBtn.setEnabled(false);
        generateBtn.addActionListener(e -> generateReport());

        bottomBar.add(generateBtn);

        add(topBar,    BorderLayout.NORTH);
        add(grid,      BorderLayout.CENTER);
        add(bottomBar, BorderLayout.SOUTH);
    }

    private void onZoneAnalyzed(Zone zone) {
        analyzedCount++;
        progressLabel.setText(analyzedCount + " / 4 zones analyzed");
        generateBtn.setEnabled(true);
    }

    private void generateReport() {
        List<Zone> analyzed = zones.stream()
            .filter(Zone::isAnalyzed)
            .collect(java.util.stream.Collectors.toList());

        NoiseReport report = new NoiseReport(analyzed);

        // Use earliest analysis date among zones (or today)
        LocalDate date = analyzed.stream()
            .map(Zone::getAnalysisDate)
            .filter(d -> d != null)
            .min(LocalDate::compareTo)
            .orElse(LocalDate.now());
        report.setReportDate(date);

        DataStore.get().saveReport(date, report);
        DataStore.get().saveZones(date, analyzed);

        onReportReady.accept(report);
    }
}
