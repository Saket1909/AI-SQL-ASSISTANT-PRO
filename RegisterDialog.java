package com.aisqlassistant.gui;

import com.aisqlassistant.controller.AuthController;

import javax.swing.*;
import java.awt.*;

/**
 * Modal dialog for creating a new account. Validates password strength and
 * confirmation match before delegating to AuthController/UserDAO.
 */
public class RegisterDialog extends JDialog {

    private final AuthController authController;
    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JPasswordField confirmField = new JPasswordField(18);
    private final JLabel statusLabel = new JLabel(" ");

    private boolean registrationSuccessful = false;
    private String registeredUsername;

    public RegisterDialog(Frame owner, AuthController authController) {
        super(owner, "Create Account", true);
        this.authController = authController;
        buildUi();
        setSize(380, 300);
        setLocationRelativeTo(owner);
        setResizable(false);
    }

    private void buildUi() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("Username:"), gbc);
        gbc.gridx = 1;
        panel.add(usernameField, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1;
        panel.add(passwordField, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        panel.add(new JLabel("Confirm Password:"), gbc);
        gbc.gridx = 1;
        panel.add(confirmField, gbc);

        JLabel hint = new JLabel("<html><i>Min 8 chars, at least 1 letter and 1 digit.</i></html>");
        hint.setFont(hint.getFont().deriveFont(11f));
        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2;
        panel.add(hint, gbc);

        gbc.gridy = 4;
        statusLabel.setForeground(Color.RED);
        panel.add(statusLabel, gbc);

        JButton createButton = new JButton("Create Account");
        JButton cancelButton = new JButton("Cancel");
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonPanel.add(cancelButton);
        buttonPanel.add(createButton);

        gbc.gridy = 5;
        panel.add(buttonPanel, gbc);

        setContentPane(panel);

        createButton.addActionListener(e -> handleRegister());
        cancelButton.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(createButton);
    }

    private void handleRegister() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        String confirm = new String(confirmField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            statusLabel.setText("All fields are required.");
            return;
        }

        String error = authController.register(username, password, confirm);
        if (error == null) {
            registrationSuccessful = true;
            registeredUsername = username;
            dispose();
        } else {
            statusLabel.setText(error);
        }
    }

    public boolean isRegistrationSuccessful() { return registrationSuccessful; }
    public String getRegisteredUsername() { return registeredUsername; }
}
