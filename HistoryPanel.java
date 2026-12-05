package com.aisqlassistant.gui;

import com.aisqlassistant.controller.SqlController;
import com.aisqlassistant.gui.components.TaskWorker;
import com.aisqlassistant.model.QueryHistory;
import com.aisqlassistant.model.User;
import com.aisqlassistant.services.ExportService;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.util.List;
import java.util.function.Consumer;

/**
 * Displays the user's saved query history with search, reopen, delete,
 * and CSV export support.
 */
public class HistoryPanel extends JPanel {

    private final User currentUser;
    private final Consumer<QueryHistory> onReopen;
    private final SqlController controller = new SqlController();
    private final ExportService exportService = new ExportService();

    private final JTextField searchField = new JTextField();
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Action", "Prompt", "Time (ms)", "Created"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable historyTable = new JTable(tableModel);
    private List<QueryHistory> currentHistory;

    public HistoryPanel(User currentUser, Consumer<QueryHistory> onReopen) {
        this.currentUser = currentUser;
        this.onReopen = onReopen;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        add(buildToolbar(), BorderLayout.NORTH);
        add(new JScrollPane(historyTable), BorderLayout.CENTER);
        add(buildActionRow(), BorderLayout.SOUTH);

        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentShown(java.awt.event.ComponentEvent e) {
                refresh();
            }
        });
    }

    private JComponent buildToolbar() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.add(new JLabel("Search history:"), BorderLayout.WEST);
        panel.add(searchField, BorderLayout.CENTER);
        JButton searchButton = new JButton("Search");
        searchButton.addActionListener(e -> handleSearch());
        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(e -> refresh());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        right.add(searchButton);
        right.add(refreshButton);
        panel.add(right, BorderLayout.EAST);
        return panel;
    }

    private JComponent buildActionRow() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        JButton reopenButton = new JButton("Reopen Selected");
        reopenButton.addActionListener(e -> handleReopen());
        JButton deleteButton = new JButton("Delete Selected");
        deleteButton.addActionListener(e -> handleDelete());
        JButton exportButton = new JButton("Export to CSV");
        exportButton.addActionListener(e -> handleExport());
        panel.add(reopenButton);
        panel.add(deleteButton);
        panel.add(exportButton);
        return panel;
    }

    public void refresh() {
        TaskWorker.run(
                () -> controller.loadHistory(currentUser.getId()),
                this::populateTable,
                error -> JOptionPane.showMessageDialog(this, error.getMessage(), "Error", JOptionPane.ERROR_MESSAGE)
        );
    }

    private void handleSearch() {
        String keyword = searchField.getText().trim();
        if (keyword.isEmpty()) {
            refresh();
            return;
        }
        TaskWorker.run(
                () -> controller.searchHistory(currentUser.getId(), keyword),
                this::populateTable,
                error -> JOptionPane.showMessageDialog(this, error.getMessage(), "Error", JOptionPane.ERROR_MESSAGE)
        );
    }

    private void populateTable(List<QueryHistory> history) {
        this.currentHistory = history;
        tableModel.setRowCount(0);
        for (QueryHistory h : history) {
            tableModel.addRow(new Object[]{
                    h.getId(),
                    h.getActionType() != null ? h.getActionType().name() : "",
                    h.getSummary(),
                    h.getExecutionTimeMs(),
                    h.getCreatedAt()
            });
        }
    }

    private void handleReopen() {
        int row = historyTable.getSelectedRow();
        if (row < 0 || currentHistory == null) {
            JOptionPane.showMessageDialog(this, "Select a history entry first.");
            return;
        }
        onReopen.accept(currentHistory.get(row));
    }

    private void handleDelete() {
        int row = historyTable.getSelectedRow();
        if (row < 0 || currentHistory == null) {
            JOptionPane.showMessageDialog(this, "Select a history entry first.");
            return;
        }
        QueryHistory selected = currentHistory.get(row);
        int confirm = JOptionPane.showConfirmDialog(this, "Delete this history entry?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            TaskWorker.run(
                    () -> controller.deleteHistory(selected.getId()),
                    success -> refresh(),
                    error -> JOptionPane.showMessageDialog(this, error.getMessage(), "Error", JOptionPane.ERROR_MESSAGE)
            );
        }
    }

    private void handleExport() {
        if (currentHistory == null || currentHistory.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No history to export.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("history.csv"));
        chooser.setFileFilter(new FileNameExtensionFilter("CSV Files", "csv"));
        int choice = chooser.showSaveDialog(this);
        if (choice == JFileChooser.APPROVE_OPTION) {
            try {
                exportService.exportHistoryToCsv(currentHistory, chooser.getSelectedFile().toPath());
                JOptionPane.showMessageDialog(this, "History exported successfully.");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Export Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
