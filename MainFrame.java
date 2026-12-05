package com.aisqlassistant.gui;

import com.aisqlassistant.model.User;
import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import java.awt.*;

/**
 * Main application shell shown after login. Provides sidebar navigation
 * between features (SQL Assistant, History, Database Explorer, Learning
 * Mode, Settings), a shared status bar, and a dark/light mode toggle.
 */
public class MainFrame extends JFrame {

    private final User currentUser;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);
    private final JLabel statusBar = new JLabel(" Ready");

    private SqlAssistantPanel sqlAssistantPanel;
    private HistoryPanel historyPanel;
    private SchemaExplorerPanel schemaExplorerPanel;
    private LearningModePanel learningModePanel;
    private SettingsPanel settingsPanel;

    public MainFrame(User currentUser) {
        super("AI SQL Assistant Pro - " + currentUser.getUsername());
        this.currentUser = currentUser;
        buildUi();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);
    }

    private void buildUi() {
        setLayout(new BorderLayout());

        add(buildSidebar(), BorderLayout.WEST);
        add(buildContentArea(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
    }

    private JComponent buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(BorderFactory.createEmptyBorder(15, 10, 15, 10));
        sidebar.setPreferredSize(new Dimension(210, 0));

        JLabel logo = new JLabel("AI SQL Assistant");
        logo.setFont(logo.getFont().deriveFont(Font.BOLD, 16f));
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        sidebar.add(logo);
        sidebar.add(Box.createRigidArea(new Dimension(0, 5)));
        JLabel userLabel = new JLabel("Signed in: " + currentUser.getUsername());
        userLabel.setFont(userLabel.getFont().deriveFont(11f));
        userLabel.setForeground(Color.GRAY);
        userLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        sidebar.add(userLabel);
        sidebar.add(Box.createRigidArea(new Dimension(0, 20)));

        sidebar.add(navButton("SQL Assistant", "SQL_ASSISTANT"));
        sidebar.add(navButton("Query History", "HISTORY"));
        sidebar.add(navButton("Database Explorer", "SCHEMA_EXPLORER"));
        sidebar.add(navButton("Learning Mode", "LEARNING"));
        sidebar.add(navButton("Settings", "SETTINGS"));

        sidebar.add(Box.createVerticalGlue());

        JToggleButton darkModeToggle = new JToggleButton("Dark Mode");
        darkModeToggle.setSelected(true);
        darkModeToggle.setAlignmentX(Component.CENTER_ALIGNMENT);
        darkModeToggle.setMaximumSize(new Dimension(180, 30));
        darkModeToggle.addActionListener(e -> toggleTheme(darkModeToggle.isSelected()));
        sidebar.add(darkModeToggle);

        sidebar.add(Box.createRigidArea(new Dimension(0, 8)));
        JButton logoutButton = new JButton("Logout");
        logoutButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        logoutButton.setMaximumSize(new Dimension(180, 30));
        logoutButton.addActionListener(e -> logout());
        sidebar.add(logoutButton);

        return sidebar;
    }

    private JButton navButton(String label, String cardName) {
        JButton button = new JButton(label);
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        button.setMaximumSize(new Dimension(180, 36));
        button.addActionListener(e -> {
            cardLayout.show(contentPanel, cardName);
            setStatus("Viewing: " + label);
        });
        return button;
    }

    private JComponent buildContentArea() {
        sqlAssistantPanel = new SqlAssistantPanel(currentUser, this::setStatus);
        historyPanel = new HistoryPanel(currentUser, sqlAssistantPanel::loadFromHistory);
        schemaExplorerPanel = new SchemaExplorerPanel(this::setStatus);
        learningModePanel = new LearningModePanel(this::setStatus);
        settingsPanel = new SettingsPanel(this::setStatus);

        contentPanel.add(sqlAssistantPanel, "SQL_ASSISTANT");
        contentPanel.add(historyPanel, "HISTORY");
        contentPanel.add(schemaExplorerPanel, "SCHEMA_EXPLORER");
        contentPanel.add(learningModePanel, "LEARNING");
        contentPanel.add(settingsPanel, "SETTINGS");

        cardLayout.show(contentPanel, "SQL_ASSISTANT");
        return contentPanel;
    }

    private JComponent buildStatusBar() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        statusBar.setFont(statusBar.getFont().deriveFont(11f));
        panel.add(statusBar, BorderLayout.WEST);
        return panel;
    }

    public void setStatus(String message) {
        statusBar.setText(" " + message);
    }

    private void toggleTheme(boolean dark) {
        try {
            if (dark) {
                UIManager.setLookAndFeel(new FlatDarkLaf());
            } else {
                UIManager.setLookAndFeel(new FlatLightLaf());
            }
            SwingUtilities.updateComponentTreeUI(this);
        } catch (Exception ex) {
            setStatus("Failed to switch theme: " + ex.getMessage());
        }
    }

    private void logout() {
        dispose();
        new LoginFrame().setVisible(true);
    }
}
