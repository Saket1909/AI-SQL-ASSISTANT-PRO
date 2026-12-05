package com.aisqlassistant;

import com.aisqlassistant.config.AppConfig;
import com.aisqlassistant.gui.LoginFrame;
import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;

/**
 * Application entry point.
 *
 * Responsibilities:
 *  - Install the FlatLaf look and feel (dark or light, based on config)
 *  - Launch the login screen on the Swing Event Dispatch Thread
 */
public class Main {

    public static void main(String[] args) {
        installLookAndFeel();

        SwingUtilities.invokeLater(() -> {
            try {
                new LoginFrame().setVisible(true);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null,
                        "Failed to start AI SQL Assistant Pro:\n" + e.getMessage(),
                        "Startup Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private static void installLookAndFeel() {
        try {
            boolean dark = AppConfig.getInstance().isDarkTheme();
            if (dark) {
                UIManager.setLookAndFeel(new FlatDarkLaf());
            } else {
                UIManager.setLookAndFeel(new FlatLightLaf());
            }
        } catch (UnsupportedLookAndFeelException e) {
            System.err.println("Could not install FlatLaf theme, falling back to default: " + e.getMessage());
        }
    }
}
