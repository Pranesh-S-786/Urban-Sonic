package com.urbansonic.ui;

import com.urbansonic.model.Zone;
import com.urbansonic.service.AudioAnalyzer;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

/**
 * ZoneAnalysisPanel (v2)
 * Now shows: avg dB, peak dB, peak duration window, date picker,
 * and a mini sparkline graph of dB over the recording.
 */
public class ZoneAnalysisPanel extends JPanel {

    private final Zone zone;
    private final AudioAnalyzer analyzer;
    private final Consumer<Zone> onAnalyzed;

    private JLabel fileLabel;
    private JLabel statusBadge;
    private JLabel avgDbLabel;
    private JLabel peakDbLabel;
    private JLabel peakTimeLabel;
    private JButton uploadBtn;
    private JButton analyzeBtn;
    private JProgressBar progressBar;
    private SparklinePanel sparkline;
    private JSpinner dateSpinner;

    private static final Color CARD_BG    = new Color(10, 22, 40);
    private static final Color BORDER_COL = new Color(30, 60, 100);
    private static final Color ACCENT     = new Color(0, 180, 230);

    public ZoneAnalysisPanel(Zone zone, AudioAnalyzer analyzer, Consumer<Zone> onAnalyzed) {
        this.zone = zone;
        this.analyzer = analyzer;
        this.onAnalyzed = onAnalyzed;
        buildUI();
    }

    private void buildUI() {
        setLayout(new BorderLayout(0, 6));
        setBackground(CARD_BG);
        setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(BORDER_COL, 1, true),
            new EmptyBorder(12, 14, 12, 14)
        ));

        // ── Header: zone name + status badge ──
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel zoneLbl = new JLabel(zone.getZoneName());
        zoneLbl.setFont(new Font("Segoe UI", Font.BOLD, 15));
        zoneLbl.setForeground(new Color(180, 220, 255));

        statusBadge = makeBadge("PENDING", new Color(100, 130, 170));

        header.add(zoneLbl, BorderLayout.WEST);
        header.add(statusBadge, BorderLayout.EAST);

        // ── Date picker row ──
        JPanel dateRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        dateRow.setOpaque(false);
        JLabel dateLbl = new JLabel("Date:");
        dateLbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        dateLbl.setForeground(new Color(80, 120, 170));

        SpinnerDateModel dm = new SpinnerDateModel();
        dateSpinner = new JSpinner(dm);
        JSpinner.DateEditor de = new JSpinner.DateEditor(dateSpinner, "dd/MM/yyyy");
        dateSpinner.setEditor(de);
        dateSpinner.setPreferredSize(new Dimension(110, 24));
        styleSpinner(dateSpinner);

        dateRow.add(dateLbl);
        dateRow.add(dateSpinner);

        // ── File row ──
        JPanel fileRow = new JPanel(new BorderLayout(6, 0));
        fileRow.setOpaque(false);

        fileLabel = new JLabel("No file selected");
        fileLabel.setFont(new Font("Courier New", Font.PLAIN, 11));
        fileLabel.setForeground(new Color(70, 100, 140));

        uploadBtn = makeBtn("Upload WAV", new Color(20, 50, 90));
        uploadBtn.addActionListener(e -> chooseFile());

        fileRow.add(fileLabel, BorderLayout.CENTER);
        fileRow.add(uploadBtn, BorderLayout.EAST);

        // ── Stats row ──
        JPanel statsRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        statsRow.setOpaque(false);

        avgDbLabel   = makeStatLabel("Avg: —");
        peakDbLabel  = makeStatLabel("Peak: —");
        peakTimeLabel = makeStatLabel("Peak @: —");

        statsRow.add(avgDbLabel);
        statsRow.add(peakDbLabel);
        statsRow.add(peakTimeLabel);

        // ── Sparkline ──
        sparkline = new SparklinePanel();
        sparkline.setPreferredSize(new Dimension(0, 46));

        // ── Progress + analyze button ──
        progressBar = new JProgressBar();
        progressBar.setIndeterminate(false);
        progressBar.setVisible(false);
        progressBar.setForeground(ACCENT);
        progressBar.setBackground(new Color(20, 40, 65));
        progressBar.setBorderPainted(false);
        progressBar.setPreferredSize(new Dimension(0, 3));

        analyzeBtn = makeBtn("Analyze", new Color(0, 90, 140));
        analyzeBtn.setEnabled(false);
        analyzeBtn.addActionListener(e -> runAnalysis());

        JPanel bottomCtrl = new JPanel(new BorderLayout(0, 3));
        bottomCtrl.setOpaque(false);
        bottomCtrl.add(statsRow, BorderLayout.CENTER);
        bottomCtrl.add(analyzeBtn, BorderLayout.EAST);

        JPanel south = new JPanel(new BorderLayout(0, 4));
        south.setOpaque(false);
        south.add(sparkline, BorderLayout.CENTER);
        south.add(progressBar, BorderLayout.NORTH);
        south.add(bottomCtrl, BorderLayout.SOUTH);

        JPanel topSection = new JPanel(new BorderLayout(0, 4));
        topSection.setOpaque(false);
        topSection.add(header, BorderLayout.NORTH);
        topSection.add(dateRow, BorderLayout.CENTER);
        topSection.add(fileRow, BorderLayout.SOUTH);

        add(topSection, BorderLayout.NORTH);
        add(south, BorderLayout.SOUTH);
    }

    private void chooseFile() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Select WAV Audio File — " + zone.getZoneName());
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("WAV Audio (*.wav)", "wav"));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File f = fc.getSelectedFile();
            zone.setAudioFilePath(f.getAbsolutePath());
            fileLabel.setText(f.getName());
            fileLabel.setForeground(new Color(0, 200, 255));
            analyzeBtn.setEnabled(true);
            statusBadge.setText("READY");
            statusBadge.setForeground(new Color(250, 200, 0));
        }
    }

    private void runAnalysis() {
        analyzeBtn.setEnabled(false);
        uploadBtn.setEnabled(false);
        progressBar.setVisible(true);
        progressBar.setIndeterminate(true);
        statusBadge.setText("ANALYZING...");
        statusBadge.setForeground(new Color(0, 200, 255));

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                analyzer.analyze(zone);
                return null;
            }

            @Override
            protected void done() {
                progressBar.setIndeterminate(false);
                progressBar.setVisible(false);
                uploadBtn.setEnabled(true);
                try {
                    get();
                    applyResults();
                    // Store selected date on zone
                    java.util.Date d = (java.util.Date) dateSpinner.getValue();
                    java.time.LocalDate ld = d.toInstant()
                        .atZone(java.time.ZoneId.systemDefault()).toLocalDate();
                    zone.setAnalysisDate(ld);
                    onAnalyzed.accept(zone);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ZoneAnalysisPanel.this,
                        "Analysis failed: " + (ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage()),
                        "Error", JOptionPane.ERROR_MESSAGE);
                    statusBadge.setText("ERROR");
                    statusBadge.setForeground(new Color(239, 68, 68));
                    analyzeBtn.setEnabled(true);
                }
            }
        };
        worker.execute();
    }

    private void applyResults() {
        double avg  = zone.getAverageDecibels();
        double peak = zone.getPeakDecibels();
        double[] history = zone.getDecibelHistory();

        // Find peak window index → approximate time
        String peakTime = "—";
        if (history != null && history.length > 0) {
            int peakIdx = 0;
            for (int i = 1; i < history.length; i++) {
                if (history[i] > history[peakIdx]) peakIdx = i;
            }
            // Each window = 4096 samples at ~44100 Hz ≈ 0.093 s
            double secs = peakIdx * (4096.0 / 44100.0);
            int mins = (int)(secs / 60);
            int s    = (int)(secs % 60);
            peakTime = String.format("%d:%02d into recording", mins, s);
            sparkline.setData(history);
        }

        Color dbColor = avg > 85 ? new Color(239,68,68)
                      : avg > 70 ? new Color(249,115,22)
                      : avg > 55 ? new Color(250,204,21)
                      : new Color(34,197,94);

        avgDbLabel.setText(String.format("Avg: %.1f dB", avg));
        avgDbLabel.setForeground(dbColor);
        peakDbLabel.setText(String.format("Peak: %.1f dB", peak));
        peakDbLabel.setForeground(new Color(239, 120, 80));
        peakTimeLabel.setText("Peak @: " + peakTime);
        peakTimeLabel.setForeground(new Color(160, 180, 210));

        String levelLabel = zone.getPollutionLevel().getLabel();
        String levelColor = zone.getPollutionLevel().getColor();
        statusBadge.setText(levelLabel.toUpperCase());
        statusBadge.setForeground(Color.decode(levelColor));
    }

    // ── Helpers ──

    private JButton makeBtn(String text, Color bg) {
        JButton btn = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color c = isEnabled() ? (getModel().isPressed() ? bg.darker() : bg) : new Color(20,30,50);
                g2.setColor(c);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.setColor(new Color(255,255,255,30));
                g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 8, 8);
                super.paintComponent(g);
                g2.dispose();
            }
        };
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setForeground(Color.WHITE);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(110, 28));
        return btn;
    }

    private JLabel makeStatLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Courier New", Font.BOLD, 11));
        lbl.setForeground(new Color(80, 120, 170));
        return lbl;
    }

    private JLabel makeBadge(String text, Color color) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Courier New", Font.BOLD, 10));
        lbl.setForeground(color);
        lbl.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(color.darker(), 1, true),
            new EmptyBorder(2, 7, 2, 7)
        ));
        return lbl;
    }

    private void styleSpinner(JSpinner sp) {
        sp.setBackground(new Color(14, 28, 50));
        sp.setForeground(new Color(180, 215, 255));
        sp.setBorder(BorderFactory.createLineBorder(new Color(30, 60, 100)));
        JFormattedTextField tf = ((JSpinner.DefaultEditor) sp.getEditor()).getTextField();
        tf.setBackground(new Color(14, 28, 50));
        tf.setForeground(new Color(180, 215, 255));
        tf.setCaretColor(ACCENT);
        tf.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
    }

    public Zone getZone() { return zone; }

    // ── Inner: small sparkline ──
    private static class SparklinePanel extends JPanel {
        private double[] data;
        SparklinePanel() { setOpaque(false); }
        void setData(double[] d) { this.data = d; repaint(); }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            int w = getWidth(), h = getHeight();
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(new Color(15, 30, 55));
            g2.fillRoundRect(0, 0, w, h, 8, 8);

            if (data == null || data.length == 0) {
                g2.setColor(new Color(50, 80, 110));
                g2.setFont(new Font("Courier New", Font.PLAIN, 10));
                g2.drawString("No data", 8, h/2 + 4);
                g2.dispose(); return;
            }

            double max = 100.0;
            float step = (float) w / data.length;
            int[] xs = new int[data.length];
            int[] ys = new int[data.length];
            for (int i = 0; i < data.length; i++) {
                xs[i] = (int)(i * step);
                ys[i] = h - 4 - (int)((data[i] / max) * (h - 8));
            }

            // Fill area
            int[] px = new int[data.length + 2];
            int[] py = new int[data.length + 2];
            px[0] = 0; py[0] = h;
            for (int i = 0; i < data.length; i++) { px[i+1] = xs[i]; py[i+1] = ys[i]; }
            px[data.length+1] = w; py[data.length+1] = h;
            g2.setColor(new Color(0, 140, 200, 40));
            g2.fillPolygon(px, py, data.length + 2);

            // Line
            g2.setStroke(new BasicStroke(1.5f));
            for (int i = 1; i < data.length; i++) {
                double db = data[i];
                Color c = db < 55 ? new Color(34,197,94) : db < 70 ? new Color(250,204,21)
                        : db < 85 ? new Color(249,115,22) : new Color(239,68,68);
                g2.setColor(c);
                g2.drawLine(xs[i-1], ys[i-1], xs[i], ys[i]);
            }

            // Axis labels
            g2.setFont(new Font("Arial", Font.PLAIN, 9));
            g2.setColor(new Color(70, 100, 140));
            g2.drawString("0 dB", 2, h - 2);
            g2.drawString("100 dB", w - 38, 10);

            g2.dispose();
        }
    }
}
