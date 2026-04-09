package com.urbansonic.ui;

import com.urbansonic.model.NoiseReport;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.net.URL;

/**
 * MainWindow — Root application frame.
 * HomePanel -> role selection -> main layout (sidebar + CardLayout)
 * ADMIN: Zone Analysis | City Report | Live Monitor
 * CIVILIAN: City Report | Live Monitor
 */
public class MainWindow extends JFrame {

    private HomePanel        homePage;
    private AnalysisPage     analysisPage;
    private ReportPanel      reportPanel;
    private LiveMonitorPanel livePanel;

    private JPanel rootCard;
    private JPanel mainLayout;
    private JPanel contentArea;

    private JButton btnAnalysis, btnReport, btnLive;
    private boolean isAdmin = false;

    private static final Color SIDEBAR_BG = new Color(5,  12, 22);
    private static final Color CONTENT_BG = new Color(6,  14, 26);
    private static final Color NAV_HOVER  = new Color(12, 28, 50);
    private static final Color NAV_ACTIVE = new Color(0,  60, 100);
    private static final Color ACCENT     = new Color(0, 190, 240);
    private static final Color TEXT_DIM   = new Color(60, 100, 150);

    public MainWindow() {
        super("UrbanSonic \u2014 Noise Pollution Monitoring System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 720);
        setMinimumSize(new Dimension(900, 600));
        setLocationRelativeTo(null);
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
        catch (Exception ignored) {}
        buildRoot();
        setVisible(true);
    }

    private void buildRoot() {
        rootCard = new JPanel(new CardLayout());
        rootCard.setBackground(CONTENT_BG);
        homePage = new HomePanel(this::onRoleSelected);
        buildMainLayout();
        rootCard.add(homePage,   "home");
        rootCard.add(mainLayout, "main");
        setContentPane(rootCard);
        ((CardLayout) rootCard.getLayout()).show(rootCard, "home");
    }

    private void onRoleSelected(String role) {
        isAdmin      = "admin".equals(role);
        analysisPage = new AnalysisPage(this::onReportGenerated);
        reportPanel  = new ReportPanel();
        livePanel    = new LiveMonitorPanel();

        contentArea.removeAll();
        contentArea.add(analysisPage, "analysis");
        contentArea.add(reportPanel,  "report");
        contentArea.add(livePanel,    "live");

        btnAnalysis.setVisible(isAdmin);

        if (isAdmin) showPage("analysis", btnAnalysis);
        else         showPage("report",   btnReport);

        ((CardLayout) rootCard.getLayout()).show(rootCard, "main");
    }

    private void buildMainLayout() {
        mainLayout = new JPanel(new BorderLayout(0, 0));
        mainLayout.setBackground(CONTENT_BG);

        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(200, 0));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(15, 35, 60)));

        // Logo
        JPanel logoArea = new JPanel(new BorderLayout());
        logoArea.setOpaque(false);
        logoArea.setBorder(new EmptyBorder(24, 16, 24, 16));
        logoArea.setMaximumSize(new Dimension(200, 100));

        JLabel logoIcon;
        URL logoUrl = getClass().getClassLoader().getResource("logo.png");
        if (logoUrl != null) {
            ImageIcon raw = new ImageIcon(logoUrl);
            Image scaled  = raw.getImage().getScaledInstance(42, 42, Image.SCALE_SMOOTH);
            logoIcon = new JLabel(new ImageIcon(scaled));
        } else {
            logoIcon = new JLabel("\u25C9");
            logoIcon.setFont(new Font("Courier New", Font.BOLD, 28));
            logoIcon.setForeground(ACCENT);
        }
        JLabel logoText = new JLabel("<html><b style='font-size:14px;color:#00beef;'>UrbanSonic</b><br>"
            + "<span style='font-size:9px;color:#2a5070;'>NOISE MONITOR</span></html>");
        JPanel logoInner = new JPanel(new BorderLayout(10, 0));
        logoInner.setOpaque(false);
        logoInner.add(logoIcon, BorderLayout.WEST);
        logoInner.add(logoText, BorderLayout.CENTER);
        logoArea.add(logoInner);
        sidebar.add(logoArea);
        sidebar.add(makeDivider());
        sidebar.add(Box.createVerticalStrut(10));

        JLabel navLabel = new JLabel("NAVIGATION");
        navLabel.setFont(new Font("Courier New", Font.PLAIN, 9));
        navLabel.setForeground(new Color(30, 60, 90));
        navLabel.setBorder(new EmptyBorder(0, 18, 6, 0));
        navLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(navLabel);

        btnAnalysis = makeNavBtn("Zone Analysis", "\u25C8");
        btnReport   = makeNavBtn("City Report",   "\u25A0");
        btnLive     = makeNavBtn("Live Monitor",  "\u2B24");

        btnAnalysis.addActionListener(e -> showPage("analysis", btnAnalysis));
        btnReport.addActionListener(e   -> showPage("report",   btnReport));
        btnLive.addActionListener(e     -> showPage("live",     btnLive));

        sidebar.add(btnAnalysis);
        sidebar.add(btnReport);
        sidebar.add(btnLive);
        sidebar.add(Box.createVerticalGlue());

        JButton logoutBtn = makeNavBtn("Log Out", "\u21E6");
        logoutBtn.addActionListener(e -> logout());
        sidebar.add(logoutBtn);
        sidebar.add(Box.createVerticalStrut(14));

        JLabel footer = new JLabel("<html><center><span style='color:#1a3550;font-size:9px;'>"
            + "Urban Noise Pollution<br>Monitoring System<br>\u00A9 2026</span></center></html>");
        footer.setAlignmentX(Component.CENTER_ALIGNMENT);
        footer.setBorder(new EmptyBorder(0, 0, 18, 0));
        sidebar.add(footer);

        contentArea = new JPanel(new CardLayout());
        contentArea.setBackground(CONTENT_BG);

        mainLayout.add(sidebar,     BorderLayout.WEST);
        mainLayout.add(contentArea, BorderLayout.CENTER);
    }

    private void showPage(String key, JButton activeNavBtn) {
        if (livePanel != null && !"live".equals(key)) livePanel.onDeactivate();
        ((CardLayout) contentArea.getLayout()).show(contentArea, key);
        for (JButton b : new JButton[]{btnAnalysis, btnReport, btnLive}) {
            if (b == null) continue;
            b.setBackground(SIDEBAR_BG);
            b.setForeground(TEXT_DIM);
        }
        if (activeNavBtn != null) {
            activeNavBtn.setBackground(NAV_ACTIVE);
            activeNavBtn.setForeground(Color.WHITE);
        }
    }

    private void onReportGenerated(NoiseReport report) {
        reportPanel.displayReport(report);
        showPage("report", btnReport);
    }

    private void logout() {
        if (livePanel != null) livePanel.onDeactivate();
        ((CardLayout) rootCard.getLayout()).show(rootCard, "home");
    }

    private JButton makeNavBtn(String text, String icon) {
        JButton btn = new JButton(icon + "  " + text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRect(0, 0, getWidth(), getHeight());
                if (getBackground().equals(NAV_ACTIVE)) {
                    g2.setColor(ACCENT);
                    g2.fillRect(0, 8, 3, getHeight() - 16);
                }
                super.paintComponent(g);
                g2.dispose();
            }
        };
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        btn.setForeground(TEXT_DIM);
        btn.setBackground(SIDEBAR_BG);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setMaximumSize(new Dimension(200, 44));
        btn.setPreferredSize(new Dimension(200, 44));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setBorder(new EmptyBorder(0, 18, 0, 0));
        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                if (!btn.getBackground().equals(NAV_ACTIVE)) {
                    btn.setBackground(NAV_HOVER);
                    btn.setForeground(new Color(130, 180, 220));
                }
            }
            @Override public void mouseExited(MouseEvent e) {
                if (!btn.getBackground().equals(NAV_ACTIVE)) {
                    btn.setBackground(SIDEBAR_BG);
                    btn.setForeground(TEXT_DIM);
                }
            }
        });
        return btn;
    }

    private JSeparator makeDivider() {
        JSeparator sep = new JSeparator();
        sep.setForeground(new Color(15, 35, 60));
        sep.setBackground(SIDEBAR_BG);
        sep.setMaximumSize(new Dimension(180, 1));
        return sep;
    }
}
