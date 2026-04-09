package com.urbansonic.ui;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.net.URL;
import java.util.function.Consumer;

/**
 * HomePanel — Landing screen with CIVILIAN / ADMIN role selection.
 * Civilian: direct access (no password).
 * Admin: password prompt (ADMIN123).
 * Calls onRoleSelected with "admin" or "civilian".
 */
public class HomePanel extends JPanel {

    private static final Color BG      = new Color(6,  14,  26);
    private static final Color CARD    = new Color(10, 22,  40);
    private static final Color BORDER  = new Color(25, 55,  90);
    private static final Color ACCENT  = new Color(0, 190, 240);
    private static final Color GREEN   = new Color(0, 160, 100);
    private static final Color GOLD    = new Color(200, 155, 0);
    private static final Color DIM     = new Color(60, 100, 150);
    private static final String ADMIN_PASSWORD = "ADMIN123";

    private final Consumer<String> onRoleSelected;

    public HomePanel(Consumer<String> onRoleSelected) {
        this.onRoleSelected = onRoleSelected;
        setLayout(new GridBagLayout());
        setBackground(BG);
        buildUI();
    }

    private void buildUI() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 36));
        wrapper.setOpaque(false);
        wrapper.setPreferredSize(new Dimension(640, 480));

        // ── Logo + title ──
        JPanel logoArea = new JPanel(new BorderLayout(16, 0));
        logoArea.setOpaque(false);
        logoArea.setBorder(new EmptyBorder(0, 0, 12, 0));

        JLabel logoImg = new JLabel();
        URL logoUrl = getClass().getClassLoader().getResource("logo.png");
        if (logoUrl != null) {
            ImageIcon icon = new ImageIcon(logoUrl);
            Image scaled   = icon.getImage().getScaledInstance(60, 60, Image.SCALE_SMOOTH);
            logoImg.setIcon(new ImageIcon(scaled));
        } else {
            logoImg.setText("\u25C9");
            logoImg.setFont(new Font("Courier New", Font.BOLD, 42));
            logoImg.setForeground(ACCENT);
        }

        JPanel titleText = new JPanel(new BorderLayout(0, 6));
        titleText.setOpaque(false);
        JLabel appName = new JLabel("UrbanSonic");
        appName.setFont(new Font("Segoe UI", Font.BOLD, 34));
        appName.setForeground(ACCENT);
        JLabel subTitle = new JLabel("Urban Noise Pollution Monitoring System");
        subTitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        subTitle.setForeground(DIM);
        titleText.add(appName, BorderLayout.NORTH);
        titleText.add(subTitle, BorderLayout.SOUTH);

        logoArea.add(logoImg,   BorderLayout.WEST);
        logoArea.add(titleText, BorderLayout.CENTER);

        JSeparator sep = new JSeparator();
        sep.setForeground(new Color(20, 50, 80));
        sep.setBackground(BG);

        JPanel header = new JPanel(new BorderLayout(0, 12));
        header.setOpaque(false);
        header.add(logoArea, BorderLayout.CENTER);
        header.add(sep,      BorderLayout.SOUTH);

        // ── Prompt ──
        JLabel prompt = new JLabel("Select your role to continue");
        prompt.setFont(new Font("Courier New", Font.PLAIN, 13));
        prompt.setForeground(DIM);
        prompt.setHorizontalAlignment(SwingConstants.CENTER);

        // ── Role cards ──
        JPanel cards = new JPanel(new GridLayout(1, 2, 24, 0));
        cards.setOpaque(false);

        cards.add(buildRoleCard(
            "CIVILIAN", "View city reports and live monitor",
            new String[]{"View City Reports", "Live Noise Monitor", "Date-wise Lookups"},
            GREEN, "\uD83D\uDC64", false
        ));
        cards.add(buildRoleCard(
            "ADMIN", "Full access including zone analysis",
            new String[]{"Upload & Analyse Audio", "Generate City Reports", "All Civilian Features"},
            GOLD, "\uD83D\uDD12", true
        ));

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(prompt, BorderLayout.NORTH);
        center.add(cards,  BorderLayout.CENTER);

        wrapper.add(header, BorderLayout.NORTH);
        wrapper.add(center, BorderLayout.CENTER);

        add(wrapper);
    }

    private JPanel buildRoleCard(String roleName, String roleDesc,
                                  String[] features, Color accent,
                                  String icon, boolean needsPassword) {
        JPanel card = new JPanel(new BorderLayout(0, 14)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g2.setColor(BORDER);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 18, 18);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(22, 22, 22, 22));

        JPanel cardHeader = new JPanel(new BorderLayout(10, 0));
        cardHeader.setOpaque(false);
        JLabel iconLbl = new JLabel(icon);
        iconLbl.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 30));
        JPanel namePanel = new JPanel(new BorderLayout(0, 4));
        namePanel.setOpaque(false);
        JLabel nameLbl = new JLabel(roleName);
        nameLbl.setFont(new Font("Segoe UI", Font.BOLD, 18));
        nameLbl.setForeground(accent);
        JLabel descLbl = new JLabel(roleDesc);
        descLbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        descLbl.setForeground(DIM);
        namePanel.add(nameLbl, BorderLayout.NORTH);
        namePanel.add(descLbl, BorderLayout.SOUTH);
        cardHeader.add(iconLbl,   BorderLayout.WEST);
        cardHeader.add(namePanel, BorderLayout.CENTER);

        JPanel featurePanel = new JPanel(new GridLayout(features.length, 1, 0, 6));
        featurePanel.setOpaque(false);
        for (String f : features) {
            JLabel fl = new JLabel("\u2713  " + f);
            fl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            fl.setForeground(new Color(120, 170, 210));
            featurePanel.add(fl);
        }

        JButton btn = new JButton(needsPassword ? "Enter as Admin" : "Enter as Civilian") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = getModel().isPressed() ? accent.darker() : accent.darker().darker();
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(accent);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 10, 10);
                super.paintComponent(g);
                g2.dispose();
            }
        };
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setForeground(accent);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(0, 38));
        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { btn.setForeground(Color.WHITE); btn.repaint(); }
            @Override public void mouseExited(MouseEvent e)  { btn.setForeground(accent); btn.repaint(); }
        });
        btn.addActionListener(e -> {
            if (needsPassword) promptAdminPassword();
            else               onRoleSelected.accept("civilian");
        });

        card.add(cardHeader,   BorderLayout.NORTH);
        card.add(featurePanel, BorderLayout.CENTER);
        card.add(btn,          BorderLayout.SOUTH);
        return card;
    }

    private void promptAdminPassword() {
        JPasswordField pwField = new JPasswordField(16);
        pwField.setBackground(new Color(14, 28, 50));
        pwField.setForeground(new Color(180, 215, 255));
        pwField.setCaretColor(ACCENT);
        pwField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(30, 60, 100)),
            BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));
        pwField.setFont(new Font("Courier New", Font.PLAIN, 14));

        JLabel msg = new JLabel("Enter admin password:");
        msg.setForeground(new Color(160, 200, 240));
        msg.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(new Color(10, 22, 40));
        panel.setBorder(new EmptyBorder(10, 10, 6, 10));
        panel.add(msg,     BorderLayout.NORTH);
        panel.add(pwField, BorderLayout.CENTER);

        UIManager.put("OptionPane.background",        new Color(10, 22, 40));
        UIManager.put("Panel.background",             new Color(10, 22, 40));
        UIManager.put("OptionPane.messageForeground", new Color(160, 200, 240));

        int result = JOptionPane.showConfirmDialog(
            this, panel, "Admin Login",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE
        );

        if (result == JOptionPane.OK_OPTION) {
            String entered = new String(pwField.getPassword());
            if (ADMIN_PASSWORD.equals(entered)) {
                onRoleSelected.accept("admin");
            } else {
                JOptionPane.showMessageDialog(this,
                    "Incorrect password.", "Access Denied", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
