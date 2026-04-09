package com.urbansonic;

import com.urbansonic.ui.MainWindow;

import javax.swing.*;
import java.awt.*;

/**
 * UrbanSonic — Urban Noise Pollution Monitoring System
 *
 * Entry point. Applies dark theme settings and launches the main window
 * on the Swing Event Dispatch Thread.
 *
 * HOW TO RUN:
 *   javac -d out $(find src -name "*.java")
 *   java -cp out com.urbansonic.Main
 *
 * Or with an IDE: Run this class directly.
 * Requires: Java 11+, standard javax.sound.sampled (included in JDK).
 * Audio input: WAV files (PCM signed, any sample rate/bit depth).
 */
public class Main {

    public static void main(String[] args) {
        applyDarkDefaults();
        SwingUtilities.invokeLater(MainWindow::new);
    }

    /**
     * Sets global Swing UIManager defaults for a consistent dark theme.
     */
    private static void applyDarkDefaults() {
        Color bg           = new Color(10, 22, 40);
        Color bg2          = new Color(6, 14, 26);
        Color text         = new Color(180, 215, 255);
        Color textDim      = new Color(60, 100, 150);
        Color border       = new Color(25, 55, 90);
        Color scrollBar    = new Color(20, 50, 80);

        UIManager.put("Panel.background",             bg2);
        UIManager.put("OptionPane.background",        bg);
        UIManager.put("OptionPane.messageForeground", text);
        UIManager.put("Button.background",            new Color(20, 50, 80));
        UIManager.put("Button.foreground",            text);
        UIManager.put("Button.border",                BorderFactory.createEmptyBorder(6, 14, 6, 14));
        UIManager.put("Label.foreground",             text);
        UIManager.put("TextField.background",         bg);
        UIManager.put("TextField.foreground",         text);
        UIManager.put("TextField.caretForeground",    text);
        UIManager.put("TextField.border",
            BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        UIManager.put("ScrollBar.background",         bg2);
        UIManager.put("ScrollBar.thumb",              scrollBar);
        UIManager.put("ScrollBar.track",              bg2);
        UIManager.put("ScrollBar.width",              8);
        UIManager.put("ScrollPane.background",        bg2);
        UIManager.put("FileChooser.background",       bg);
        UIManager.put("FileChooser.foreground",       text);
        UIManager.put("List.background",              bg);
        UIManager.put("List.foreground",              text);
        UIManager.put("List.selectionBackground",     new Color(0, 60, 100));
        UIManager.put("List.selectionForeground",     Color.WHITE);
        UIManager.put("Table.background",             bg);
        UIManager.put("Table.foreground",             text);
        UIManager.put("ComboBox.background",          bg);
        UIManager.put("ComboBox.foreground",          text);
        UIManager.put("ProgressBar.background",       new Color(15, 35, 60));
        UIManager.put("ProgressBar.foreground",       new Color(0, 190, 240));
        UIManager.put("ProgressBar.border",           BorderFactory.createEmptyBorder());
    }
}
