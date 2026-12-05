package com.aisqlassistant.gui;

import com.aisqlassistant.controller.AuthController;
import com.aisqlassistant.database.DatabaseManager;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;

/**
 * Landing screen: lets a user log in or open the registration dialog.
 * Verifies DB connectivity before attempting login so connection issues
 * produce a clear message rather than a confusing stack trace.
 */
public class LoginFrame extends JFrame {

    private final AuthController authController = new AuthController();

    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JLabel statusLabel = new JLabel(" ");

    public LoginFrame() {
        super("AI SQL Assistant Pro - Login");
        buildUi();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(420, 380);
        setLocationRelativeTo(null);
        setResizable(false);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));

        JLabel title = new JLabel("AI SQL Assistant Pro", SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));

        JLabel subtitle = new JLabel("Generate. Execute. Explain. Optimize. Debug.", SwingConstants.CENTER);
        subtitle.setForeground(Color.GRAY);

        JPanel header = new JPanel(new GridLayout(2, 1));
        header.add(title);
        header.add(subtitle);
        root.add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        form.add(new JLabel("Username:"), gbc);
        gbc.gridx = 1;
        form.add(usernameField, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        form.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1;
        form.add(passwordField, gbc);

        JButton loginButton = new JButton("Login");
        JButton registerButton = new JButton("Create Account");

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 1;
        form.add(registerButton, gbc);
        gbc.gridx = 1;
        form.add(loginButton, gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2;
        statusLabel.setForeground(Color.RED);
        form.add(statusLabel, gbc);

        root.add(form, BorderLayout.CENTER);

        JLabel footer = new JLabel("Sample login: create an account to get started.", SwingConstants.CENTER);
        footer.setFont(footer.getFont().deriveFont(11f));
        footer.setForeground(Color.GRAY);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);

        loginButton.addActionListener(this::handleLogin);
        registerButton.addActionListener(this::openRegisterDialog);
        getRootPane().setDefaultButton(loginButton);
    }

    private void handleLogin(ActionEvent e) {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            statusLabel.setText("Please enter both username and password.");
            return;
        }

        if (!DatabaseManager.getInstance().testConnection()) {
            statusLabel.setText("Cannot reach the database. Check MySQL is running and config.properties is correct.");
            return;
        }

        boolean success = authController.login(username, password);
        if (success) {
            statusLabel.setForeground(new Color(0, 130, 0));
            statusLabel.setText("Login successful.");
            MainFrame mainFrame = new MainFrame(authController.getCurrentUser());
            mainFrame.setVisible(true);
            dispose();
        } else {
            statusLabel.setForeground(Color.RED);
            statusLabel.setText("Invalid username or password.");
        }
    }

    private void openRegisterDialog(ActionEvent e) {
        RegisterDialog dialog = new RegisterDialog(this, authController);
        dialog.setVisible(true);
        if (dialog.isRegistrationSuccessful()) {
            statusLabel.setForeground(new Color(0, 130, 0));
            statusLabel.setText("Account created. You can now log in.");
            usernameField.setText(dialog.getRegisteredUsername());
        }
    }
}
