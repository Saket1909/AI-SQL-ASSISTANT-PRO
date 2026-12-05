package com.aisqlassistant.gui;

import com.aisqlassistant.config.AppConfig;
import com.aisqlassistant.database.DatabaseManager;

import javax.swing.*;
import java.awt.*;
import java.io.FileWriter;
import java.io.IOException;
import java.util.function.Consumer;

/**
 * Settings screen: shows where configuration is stored, lets the user
 * test the database connection, and edit the Gemini API key without
 * touching source code. Changes are written back to an external
 * config.properties file next to the application so secrets never live
 * in source control.
 */
public class SettingsPanel extends JPanel {

    private final Consumer<String> statusUpdater;
    private final AppConfig config = AppConfig.getInstance();

    private final JTextField dbUrlField = new JTextField(30);
    private final JTextField dbUserField = new JTextField(30);
    private final JPasswordField dbPasswordField = new JPasswordField(30);
    private final JPasswordField apiKeyField = new JPasswordField(30);
    private final JLabel connectionStatus = new JLabel(" ");

    public SettingsPanel(Consumer<String> statusUpdater) {
        this.statusUpdater = statusUpdater;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        dbUrlField.setText(nullSafe(config.getDbUrl()));
        dbUserField.setText(nullSafe(config.getDbUsername()));
        dbPasswordField.setText(nullSafe(config.getDbPassword()));
        apiKeyField.setText(nullSafe(config.getGeminiApiKey()));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Configuration (stored in config.properties, never hardcoded)"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0; gbc.gridy = 0;
        form.add(new JLabel("MySQL JDBC URL:"), gbc);
        gbc.gridx = 1;
        form.add(dbUrlField, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        form.add(new JLabel("MySQL Username:"), gbc);
        gbc.gridx = 1;
        form.add(dbUserField, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        form.add(new JLabel("MySQL Password:"), gbc);
        gbc.gridx = 1;
        form.add(dbPasswordField, gbc);

        gbc.gridx = 0; gbc.gridy = 3;
        form.add(new JLabel("Gemini API Key:"), gbc);
        gbc.gridx = 1;
        form.add(apiKeyField, gbc);

        JButton testButton = new JButton("Test Database Connection");
        testButton.addActionListener(e -> testConnection());
        gbc.gridx = 0; gbc.gridy = 4;
        form.add(testButton, gbc);

        gbc.gridx = 1;
        connectionStatus.setForeground(Color.GRAY);
        form.add(connectionStatus, gbc);

        JButton saveButton = new JButton("Save Settings");
        saveButton.addActionListener(e -> saveSettings());
        gbc.gridx = 0; gbc.gridy = 5; gbc.gridwidth = 2;
        form.add(saveButton, gbc);

        add(form, BorderLayout.NORTH);

        JTextArea note = new JTextArea(
                "Note: settings are written to a config.properties file next to the application jar.\n" +
                "Restart the application after saving for all changes to take full effect.");
        note.setEditable(false);
        note.setOpaque(false);
        note.setLineWrap(true);
        note.setWrapStyleWord(true);
        add(note, BorderLayout.CENTER);
    }

    private void testConnection() {
        boolean success = DatabaseManager.getInstance().testConnection();
        connectionStatus.setForeground(success ? new Color(0, 130, 0) : Color.RED);
        connectionStatus.setText(success ? "Connection successful." : "Connection failed. Check credentials.");
        statusUpdater.accept(success ? "Database connection OK." : "Database connection failed.");
    }

    private void saveSettings() {
        java.util.Properties props = new java.util.Properties();
        props.setProperty("db.url", dbUrlField.getText().trim());
        props.setProperty("db.username", dbUserField.getText().trim());
        props.setProperty("db.password", new String(dbPasswordField.getPassword()));
        props.setProperty("gemini.api.key", new String(apiKeyField.getPassword()));
        props.setProperty("gemini.model", config.getGeminiModel());
        props.setProperty("gemini.api.url", config.getGeminiApiUrl());
        props.setProperty("app.theme", config.isDarkTheme() ? "dark" : "light");

        try (FileWriter writer = new FileWriter("config.properties")) {
            props.store(writer, "AI SQL Assistant Pro - user configuration");
            statusUpdater.accept("Settings saved. Restart the app to apply all changes.");
            JOptionPane.showMessageDialog(this, "Settings saved to config.properties.");
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Failed to save settings: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String nullSafe(String s) {
        return s == null ? "" : s;
    }
}
