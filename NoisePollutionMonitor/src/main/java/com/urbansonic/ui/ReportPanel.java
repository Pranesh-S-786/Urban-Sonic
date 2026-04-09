package com.urbansonic.ui;

import com.urbansonic.model.NoiseReport;
import com.urbansonic.model.Zone;
import com.urbansonic.util.DataStore;
import com.urbansonic.util.ReportExporter;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

/**
 * ReportPanel — city noise report viewer.
 * Supports: Day | Custom Range | This Week | This Month views.
 * Both ADMIN and CIVILIAN can access this page.
 */
public class ReportPanel extends JPanel {

    private final JPanel   contentPanel;
    private final JScrollPane scrollPane;
    private final JButton  exportBtn;
    private NoiseReport currentReport;

    private final JComboBox<String> viewCombo;
    private final JSpinner dateFrom, dateTo;
    private JLabel toLabel;
    private final JButton loadBtn;

    private static final Color BG     = new Color(6,  14, 26);
    private static final Color CARD   = new Color(10, 22, 40);
    private static final Color BORDER = new Color(25, 55, 90);
    private static final Color ACCENT = new Color(0, 190, 240);

    public ReportPanel() {
        setLayout(new BorderLayout(0, 0));
        setBackground(BG);

        // Top bar
        JPanel topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setBackground(new Color(8, 18, 34));
        topBar.setBorder(new EmptyBorder(14, 22, 14, 22));

        JLabel title = new JLabel("\u25A0  CITY NOISE POLLUTION REPORT");
        title.setFont(new Font("Courier New", Font.BOLD, 16));
        title.setForeground(ACCENT);

        exportBtn = makeButton("Export Report", new Color(0, 80, 130));
        exportBtn.setEnabled(false);
        exportBtn.addActionListener(e -> exportReport());

        topBar.add(title,     BorderLayout.WEST);
        topBar.add(exportBtn, BorderLayout.EAST);

        // Filter bar
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        filterBar.setBackground(new Color(7, 16, 30));
        filterBar.setBorder(new EmptyBorder(0, 12, 0, 12));

        JLabel viewLbl = new JLabel("View:");
        viewLbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        viewLbl.setForeground(new Color(100, 150, 200));

        viewCombo = new JComboBox<>(new String[]{"Day", "Custom Range", "This Week", "This Month"});
        viewCombo.setBackground(new Color(12, 26, 48));
        viewCombo.setForeground(new Color(180, 215, 255));
        viewCombo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        viewCombo.setPreferredSize(new Dimension(150, 28));
        viewCombo.addActionListener(e -> updateFilterVisibility());

        JLabel fromLbl = new JLabel("Date:");
        fromLbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        fromLbl.setForeground(new Color(100, 150, 200));

        dateFrom = makeDateSpinner();
        dateTo   = makeDateSpinner();

        toLabel = new JLabel("to");
        toLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        toLabel.setForeground(new Color(100, 150, 200));

        loadBtn = makeButton("Load", new Color(0, 100, 160));
        loadBtn.setPreferredSize(new Dimension(80, 28));
        loadBtn.addActionListener(e -> loadReport());

        filterBar.add(viewLbl);  filterBar.add(viewCombo);
        filterBar.add(Box.createHorizontalStrut(8));
        filterBar.add(fromLbl);  filterBar.add(dateFrom);
        filterBar.add(toLabel);  filterBar.add(dateTo);
        filterBar.add(loadBtn);

        JPanel northStack = new JPanel(new BorderLayout());
        northStack.add(topBar,    BorderLayout.NORTH);
        northStack.add(filterBar, BorderLayout.SOUTH);

        // Content
        contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBackground(BG);
        contentPanel.setBorder(new EmptyBorder(20, 22, 20, 22));

        scrollPane = new JScrollPane(contentPanel);
        scrollPane.setBorder(null);
        scrollPane.setBackground(BG);
        scrollPane.getViewport().setBackground(BG);
        scrollPane.getVerticalScrollBar().setUnitIncrement(14);

        showPlaceholder();
        updateFilterVisibility();

        add(northStack, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
    }

    private void updateFilterVisibility() {
        String sel        = (String) viewCombo.getSelectedItem();
        boolean showRange = "Custom Range".equals(sel);
        boolean showDate  = "Day".equals(sel) || showRange;
        dateFrom.setVisible(showDate);
        toLabel.setVisible(showRange);
        dateTo.setVisible(showRange);
        filterBar().revalidate();
    }

    private JPanel filterBar() {
        return (JPanel) dateFrom.getParent();
    }

    private JSpinner makeDateSpinner() {
        SpinnerDateModel dm = new SpinnerDateModel();
        JSpinner sp = new JSpinner(dm);
        JSpinner.DateEditor de = new JSpinner.DateEditor(sp, "dd/MM/yyyy");
        sp.setEditor(de);
        sp.setPreferredSize(new Dimension(110, 28));
        sp.setBackground(new Color(12, 26, 48));
        sp.setForeground(new Color(180, 215, 255));
        JFormattedTextField tf = ((JSpinner.DefaultEditor) sp.getEditor()).getTextField();
        tf.setBackground(new Color(12, 26, 48));
        tf.setForeground(new Color(180, 215, 255));
        tf.setCaretColor(ACCENT);
        return sp;
    }

    private void loadReport() {
        String mode = (String) viewCombo.getSelectedItem();

        switch (mode) {
            case "Day": {
                java.util.Date d1 = (java.util.Date) dateFrom.getValue();
                LocalDate from = toLocal(d1);
                NoiseReport r  = DataStore.get().getReport(from);
                if (r != null) { displayReport(r, "Report for " + fmt(from)); }
                else showNoData("No report found for " + fmt(from) + ".\nAnalyse zones on the Analysis page first.");
                break;
            }
            case "Custom Range": {
                java.util.Date d1 = (java.util.Date) dateFrom.getValue();
                java.util.Date d2 = (java.util.Date) dateTo.getValue();
                LocalDate from    = toLocal(d1);
                LocalDate to      = toLocal(d2);
                List<NoiseReport> reports = DataStore.get().getReportsInRange(from, to);
                if (reports.isEmpty()) { showNoData("No reports in selected range."); return; }
                displayAggregated(reports, "Combined Report: " + fmt(from) + " \u2192 " + fmt(to));
                break;
            }
            case "This Week": {
                List<NoiseReport> reports = DataStore.get().getWeekReports(LocalDate.now());
                if (reports.isEmpty()) { showNoData("No reports this week."); return; }
                displayAggregated(reports, "This Week's Report");
                break;
            }
            case "This Month": {
                YearMonth ym = YearMonth.now();
                List<NoiseReport> reports = DataStore.get().getMonthReports(ym.getYear(), ym.getMonthValue());
                if (reports.isEmpty()) { showNoData("No reports this month."); return; }
                String monthName = ym.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                    + " " + ym.getYear() + " Report";
                displayAggregated(reports, monthName);
                break;
            }
        }
    }

    // ── Public: called by MainWindow after report generation ──────────────────
    public void displayReport(NoiseReport report) {
        displayReport(report, "Latest Report");
    }

    // ── Single-report display ─────────────────────────────────────────────────
    private void displayReport(NoiseReport report, String header) {
        this.currentReport = report;
        contentPanel.removeAll();

        contentPanel.add(sectionHeader(header));
        contentPanel.add(Box.createVerticalStrut(12));
        contentPanel.add(buildSummaryCard(report));
        contentPanel.add(Box.createVerticalStrut(18));
        contentPanel.add(sectionHeader("ZONE-BY-ZONE ANALYSIS"));
        contentPanel.add(Box.createVerticalStrut(10));
        for (Zone z : report.getZones()) {
            if (!z.isAnalyzed()) continue;
            contentPanel.add(buildZoneCard(z));
            contentPanel.add(Box.createVerticalStrut(12));
        }
        contentPanel.add(sectionHeader("RECOMMENDATIONS"));
        contentPanel.add(Box.createVerticalStrut(10));
        contentPanel.add(buildRecsCard(report.getRecommendations()));
        contentPanel.add(Box.createVerticalStrut(20));

        exportBtn.setEnabled(true);
        refresh();
    }

    // ── Aggregated multi-report display ───────────────────────────────────────
    private void displayAggregated(List<NoiseReport> reports, String header) {
        currentReport = null;
        contentPanel.removeAll();
        contentPanel.add(sectionHeader(header + "  (" + reports.size() + " sessions)"));
        contentPanel.add(Box.createVerticalStrut(12));

        double totalAvg  = reports.stream().mapToDouble(NoiseReport::getCityAverageDecibels).average().orElse(0);
        double peakMax   = reports.stream().flatMap(r -> r.getZones().stream())
                                  .mapToDouble(Zone::getPeakDecibels).max().orElse(0);

        JPanel sumCard = makeCard();
        sumCard.setLayout(new GridLayout(1, 3, 20, 0));
        sumCard.setBorder(new EmptyBorder(16, 22, 16, 22));
        addField(sumCard, "SESSIONS",      String.valueOf(reports.size()), new Color(100, 180, 240));
        addField(sumCard, "COMBINED AVG",  String.format("%.1f dB", totalAvg), colorForDb(totalAvg));
        addField(sumCard, "OVERALL PEAK",  String.format("%.1f dB", peakMax),  new Color(239, 100, 80));
        contentPanel.add(sumCard);
        contentPanel.add(Box.createVerticalStrut(18));

        DateTimeFormatter fmt2 = DateTimeFormatter.ofPattern("dd MMM yyyy");
        for (NoiseReport r : reports) {
            String dayLabel = r.getReportDate() != null ? r.getReportDate().format(fmt2) : "Session";
            contentPanel.add(sectionHeader(dayLabel));
            contentPanel.add(Box.createVerticalStrut(8));
            contentPanel.add(buildSummaryCard(r));
            contentPanel.add(Box.createVerticalStrut(14));
        }

        exportBtn.setEnabled(false);
        refresh();
    }

    // ── Card builders ─────────────────────────────────────────────────────────
    private JPanel buildSummaryCard(NoiseReport r) {
        JPanel card = makeCard();
        card.setLayout(new GridLayout(2, 2, 20, 10));
        card.setBorder(new EmptyBorder(18, 22, 18, 22));
        addField(card, "CITY AVERAGE",  String.format("%.1f dB", r.getCityAverageDecibels()), colorForDb(r.getCityAverageDecibels()));
        addField(card, "OVERALL STATUS", r.getOverallCityStatus(), colorForStatus(r.getOverallCityStatus()));
        addField(card, "MOST AFFECTED",  r.getWorstZone() != null ? r.getWorstZone().getZoneName() : "\u2014", new Color(239, 68, 68));
        addField(card, "LEAST AFFECTED", r.getBestZone()  != null ? r.getBestZone().getZoneName()  : "\u2014", new Color(34, 197, 94));
        return card;
    }

    private JPanel buildZoneCard(Zone z) {
        JPanel card = makeCard();
        card.setLayout(new BorderLayout(16, 0));
        Color levelColor = Color.decode(z.getPollutionLevel().getColor());
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 4, 0, 0, levelColor),
            new EmptyBorder(12, 14, 12, 14)));

        JPanel left = new JPanel(new GridLayout(4, 1, 0, 4));
        left.setOpaque(false);
        left.setPreferredSize(new Dimension(210, 0));

        JLabel nameLbl = new JLabel(z.getZoneName());
        nameLbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
        nameLbl.setForeground(new Color(180, 215, 255));

        JLabel lvlLbl = new JLabel("\u25CF " + z.getPollutionLevel().getLabel().toUpperCase());
        lvlLbl.setFont(new Font("Courier New", Font.BOLD, 12));
        lvlLbl.setForeground(levelColor);

        JLabel statsLbl = new JLabel(String.format("Avg %.1f dB  |  Peak %.1f dB",
            z.getAverageDecibels(), z.getPeakDecibels()));
        statsLbl.setFont(new Font("Courier New", Font.PLAIN, 11));
        statsLbl.setForeground(new Color(80, 120, 170));

        String peakStr = z.getPeakTimeLabel() != null ? "Peak @ " + z.getPeakTimeLabel() : "";
        JLabel peakTimeLbl = new JLabel(peakStr);
        peakTimeLbl.setFont(new Font("Courier New", Font.PLAIN, 10));
        peakTimeLbl.setForeground(new Color(60, 100, 150));

        left.add(nameLbl); left.add(lvlLbl); left.add(statsLbl); left.add(peakTimeLbl);

        // dB fill bar
        JPanel bar = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                g2.setColor(new Color(15, 35, 60)); g2.fillRoundRect(0,0,w,h,8,8);
                double frac  = Math.min(z.getAverageDecibels() / 100.0, 1.0);
                int fillW    = (int)(frac * (w - 4));
                g2.setColor(levelColor.darker()); g2.fillRoundRect(2,2,fillW,h-4,6,6);
                g2.setFont(new Font("Courier New", Font.BOLD, 11)); g2.setColor(Color.WHITE);
                String pct = String.format("%.1f%%", frac * 100);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(pct, w/2 - fm.stringWidth(pct)/2, h/2+4);
                g2.dispose();
            }
        };
        bar.setOpaque(false);
        bar.setPreferredSize(new Dimension(0, 34));

        // Sparkline
        ZoneSparkline spark = new ZoneSparkline(z.getDecibelHistory());
        spark.setPreferredSize(new Dimension(0, 44));

        JLabel recLbl = new JLabel("<html>" + z.getRecommendation() + "</html>");
        recLbl.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        recLbl.setForeground(new Color(100, 145, 190));

        JPanel right = new JPanel(new BorderLayout(0, 6));
        right.setOpaque(false);
        right.add(bar,    BorderLayout.NORTH);
        right.add(spark,  BorderLayout.CENTER);
        right.add(recLbl, BorderLayout.SOUTH);

        card.add(left,  BorderLayout.WEST);
        card.add(right, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildRecsCard(List<String> recs) {
        JPanel card = makeCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(14, 20, 14, 20));
        for (String rec : recs) {
            JLabel lbl = new JLabel("<html>" + rec + "</html>");
            lbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            lbl.setForeground(new Color(160, 200, 240));
            lbl.setBorder(new EmptyBorder(4, 0, 4, 0));
            lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.add(lbl);
        }
        return card;
    }

    // ── Placeholders ─────────────────────────────────────────────────────────
    private void showPlaceholder() {
        contentPanel.removeAll();
        JLabel ph = new JLabel("<html><center><br><br>"
            + "<span style='color:#2a5070;font-size:16px;'>No report loaded.</span><br><br>"
            + "<span style='color:#1a3550;font-size:12px;'>Select a date view and click Load,<br>"
            + "or generate a report from the Analysis page.</span></center></html>");
        ph.setHorizontalAlignment(SwingConstants.CENTER);
        ph.setAlignmentX(Component.CENTER_ALIGNMENT);
        contentPanel.add(Box.createVerticalStrut(60));
        contentPanel.add(ph);
        refresh();
    }

    private void showNoData(String msg) {
        contentPanel.removeAll();
        JLabel lbl = new JLabel("<html><center><br><br>"
            + "<span style='color:#2a5070;font-size:14px;'>" + msg.replace("\n","<br>") + "</span>"
            + "</center></html>");
        lbl.setHorizontalAlignment(SwingConstants.CENTER);
        lbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        contentPanel.add(Box.createVerticalStrut(60));
        contentPanel.add(lbl);
        refresh();
    }

    // ── Export ────────────────────────────────────────────────────────────────
    private void exportReport() {
        if (currentReport == null) return;
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Save Report");
        fc.setSelectedFile(new java.io.File(ReportExporter.suggestedFileName(currentReport)));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                ReportExporter.exportToText(currentReport, fc.getSelectedFile().getAbsolutePath());
                JOptionPane.showMessageDialog(this, "Report saved!", "Export Complete", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Failed: " + ex.getMessage(), "Export Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private void refresh() { contentPanel.revalidate(); contentPanel.repaint();
                             scrollPane.getVerticalScrollBar().setValue(0); }

    private String fmt(LocalDate d) { return d.format(DateTimeFormatter.ofPattern("dd MMM yyyy")); }
    private LocalDate toLocal(java.util.Date d) {
        return d.toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate();
    }

    private JPanel makeCard() {
        JPanel p = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD);   g2.fillRoundRect(0,0,getWidth(),getHeight(),14,14);
                g2.setColor(BORDER); g2.setStroke(new BasicStroke(1));
                g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,14,14);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 400));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }

    private JLabel sectionHeader(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Courier New", Font.BOLD, 11));
        lbl.setForeground(new Color(50, 100, 150));
        lbl.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0,0,1,0,new Color(20,50,80)),
            new EmptyBorder(0,0,6,0)));
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        lbl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        return lbl;
    }

    private void addField(JPanel parent, String label, String value, Color valueColor) {
        JPanel cell = new JPanel(new BorderLayout(0, 4));
        cell.setOpaque(false);
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Courier New", Font.PLAIN, 10));
        lbl.setForeground(new Color(50, 90, 130));
        JLabel val = new JLabel(value);
        val.setFont(new Font("Segoe UI", Font.BOLD, 15));
        val.setForeground(valueColor);
        cell.add(lbl, BorderLayout.NORTH);
        cell.add(val, BorderLayout.CENTER);
        parent.add(cell);
    }

    private Color colorForDb(double db) {
        if (db < 55) return new Color(34, 197, 94);
        if (db < 70) return new Color(250, 204, 21);
        if (db < 85) return new Color(249, 115, 22);
        return new Color(239, 68, 68);
    }
    private Color colorForStatus(String s) {
        if (s.startsWith("ACCEPTABLE")) return new Color(34, 197, 94);
        if (s.startsWith("MODERATE"))   return new Color(250, 204, 21);
        if (s.startsWith("HIGH"))       return new Color(249, 115, 22);
        return new Color(239, 68, 68);
    }

    private JButton makeButton(String text, Color bg) {
        JButton btn = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color c = isEnabled() ? (getModel().isPressed() ? bg.darker() : bg) : new Color(20,30,50);
                g2.setColor(c); g2.fillRoundRect(0,0,getWidth(),getHeight(),10,10);
                super.paintComponent(g); g2.dispose();
            }
        };
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setForeground(Color.WHITE);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(140, 32));
        return btn;
    }

    // ── Inner sparkline ───────────────────────────────────────────────────────
    private static class ZoneSparkline extends JPanel {
        private final double[] data;
        ZoneSparkline(double[] d) { this.data = d; setOpaque(false); }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            int w = getWidth(), h = getHeight();
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(12, 28, 50)); g2.fillRoundRect(0,0,w,h,6,6);
            if (data == null || data.length < 2) { g2.dispose(); return; }
            float step = (float) w / data.length;
            int[] xs = new int[data.length], ys = new int[data.length];
            for (int i = 0; i < data.length; i++) {
                xs[i] = (int)(i * step);
                ys[i] = h - 4 - (int)((Math.min(data[i], 100.0) / 100.0) * (h - 8));
            }
            g2.setStroke(new BasicStroke(1.5f));
            for (int i = 1; i < data.length; i++) {
                double db = data[i];
                Color c = db < 55 ? new Color(34,197,94) : db < 70 ? new Color(250,204,21)
                        : db < 85 ? new Color(249,115,22) : new Color(239,68,68);
                g2.setColor(c);
                g2.drawLine(xs[i-1], ys[i-1], xs[i], ys[i]);
            }
            g2.dispose();
        }
    }
}
