package com.aisqlassistant.gui;

import com.aisqlassistant.controller.SqlController;
import com.aisqlassistant.database.SchemaDAO;
import com.aisqlassistant.gui.components.LoadingSpinner;
import com.aisqlassistant.gui.components.SqlAutoComplete;
import com.aisqlassistant.gui.components.TaskWorker;
import com.aisqlassistant.model.QueryHistory;
import com.aisqlassistant.model.QueryResult;
import com.aisqlassistant.model.TableInfo;
import com.aisqlassistant.services.ExportService;
import com.aisqlassistant.services.GeminiService;
import com.aisqlassistant.utils.SqlTextUtil;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/**
 * The heart of the application: lets the user type a natural-language
 * request, generate SQL from it, execute the SQL, and ask the AI to
 * explain, optimize, or debug it. All AI/DB calls run on background
 * threads via TaskWorker so the UI never freezes.
 */
public class SqlAssistantPanel extends JPanel {

    private final com.aisqlassistant.model.User currentUser;
    private final Consumer<String> statusUpdater;
    private final SqlController controller = new SqlController();
    private final ExportService exportService = new ExportService();
    private final SchemaDAO schemaDAO = new SchemaDAO();

    private final JTextField promptField = new JTextField();
    private final JTextArea sqlEditor = new JTextArea();
    private final JTextArea aiOutputArea = new JTextArea();
    private final JTextField lastErrorField = new JTextField();
    private final JTable resultsTable = new JTable();
    private final JLabel statsLabel = new JLabel("Rows: 0 | Time: 0 ms");
    private final LoadingSpinner spinner = new LoadingSpinner();

    private String lastExecutionError = "";

    public SqlAssistantPanel(com.aisqlassistant.model.User currentUser, Consumer<String> statusUpdater) {
        this.currentUser = currentUser;
        this.statusUpdater = statusUpdater;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        add(buildPromptBar(), BorderLayout.NORTH);
        add(buildCenterSplit(), BorderLayout.CENTER);

        new SqlAutoComplete(sqlEditor);
    }

    private JComponent buildPromptBar() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        JLabel label = new JLabel("Describe what you want in plain English:");
        promptField.setToolTipText("e.g. Show all employees earning more than 50000");

        JButton generateButton = new JButton("Generate SQL");
        generateButton.addActionListener(e -> handleGenerate());

        JPanel top = new JPanel(new BorderLayout(8, 4));
        top.add(label, BorderLayout.NORTH);

        JPanel inputRow = new JPanel(new BorderLayout(8, 0));
        inputRow.add(promptField, BorderLayout.CENTER);
        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        rightControls.add(spinner);
        rightControls.add(generateButton);
        inputRow.add(rightControls, BorderLayout.EAST);
        top.add(inputRow, BorderLayout.CENTER);

        panel.add(top, BorderLayout.CENTER);
        return panel;
    }

    private JComponent buildCenterSplit() {
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        split.setResizeWeight(0.45);
        split.setTopComponent(buildSqlEditorArea());
        split.setBottomComponent(buildOutputTabs());
        return split;
    }

    private JComponent buildSqlEditorArea() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setBorder(BorderFactory.createTitledBorder("SQL Editor"));

        sqlEditor.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        sqlEditor.setLineWrap(true);
        JScrollPane scroll = new JScrollPane(sqlEditor);
        panel.add(scroll, BorderLayout.CENTER);

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        buttonRow.add(makeButton("Execute", this::handleExecute));
        buttonRow.add(makeButton("Explain", this::handleExplain));
        buttonRow.add(makeButton("Optimize", this::handleOptimize));
        buttonRow.add(makeButton("Debug", this::handleDebug));
        buttonRow.add(makeButton("Copy", this::handleCopy));
        buttonRow.add(makeButton("Save (.sql)", this::handleSaveSql));
        buttonRow.add(makeButton("Clear", this::handleClear));
        panel.add(buttonRow, BorderLayout.SOUTH);

        return panel;
    }

    private JButton makeButton(String label, Runnable action) {
        JButton button = new JButton(label);
        button.addActionListener(e -> action.run());
        return button;
    }

    private JComponent buildOutputTabs() {
        JTabbedPane tabs = new JTabbedPane();

        JPanel resultsPanel = new JPanel(new BorderLayout(6, 6));
        resultsPanel.add(new JScrollPane(resultsTable), BorderLayout.CENTER);
        JPanel resultsFooter = new JPanel(new BorderLayout());
        resultsFooter.add(statsLabel, BorderLayout.WEST);
        JButton exportExcel = new JButton("Export Results to Excel");
        exportExcel.addActionListener(e -> handleExportResults());
        resultsFooter.add(exportExcel, BorderLayout.EAST);
        resultsPanel.add(resultsFooter, BorderLayout.SOUTH);
        tabs.addTab("Results", resultsPanel);

        JPanel aiPanel = new JPanel(new BorderLayout(6, 6));
        aiOutputArea.setEditable(false);
        aiOutputArea.setLineWrap(true);
        aiOutputArea.setWrapStyleWord(true);
        aiOutputArea.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        aiPanel.add(new JScrollPane(aiOutputArea), BorderLayout.CENTER);
        tabs.addTab("AI Output (Explain / Optimize / Debug)", aiPanel);

        JPanel debugPanel = new JPanel(new BorderLayout(6, 6));
        debugPanel.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        debugPanel.add(new JLabel("Database error to debug (auto-filled after a failed Execute):"), BorderLayout.NORTH);
        debugPanel.add(new JScrollPane(lastErrorField), BorderLayout.CENTER);
        tabs.addTab("Last Error", debugPanel);

        return tabs;
    }

    // ---------------------------------------------------------------
    // Action handlers
    // ---------------------------------------------------------------

    private void handleGenerate() {
        String prompt = promptField.getText().trim();
        if (SqlTextUtil.isBlank(prompt)) {
            statusUpdater.accept("Please describe what you want first.");
            return;
        }
        setBusy(true, "Generating SQL...");

        List<TableInfo> tables = schemaDAO.loadSchema();
        String schemaContext = controller.buildSchemaContext(tables);

        TaskWorker.run(
                () -> {
                    try {
                        return controller.generateSql(prompt, schemaContext, currentUser.getId());
                    } catch (GeminiService.GeminiException e) {
                        throw new RuntimeException(e);
                    }
                },
                sql -> {
                    sqlEditor.setText(sql);
                    setBusy(false, "SQL generated successfully.");
                },
                error -> {
                    setBusy(false, "Generation failed.");
                    showError(error);
                }
        );
    }

    private void handleExecute() {
        String sql = sqlEditor.getText().trim();
        if (SqlTextUtil.isBlank(sql)) {
            statusUpdater.accept("SQL editor is empty. Nothing to execute.");
            return;
        }
        setBusy(true, "Executing query...");

        TaskWorker.run(
                () -> controller.executeSql(sql, currentUser.getId()),
                this::displayResult,
                error -> {
                    setBusy(false, "Execution failed.");
                    showError(error);
                }
        );
    }

    private void displayResult(QueryResult result) {
        setBusy(false, "Execution finished.");
        if (result.isSuccess()) {
            resultsTable.setModel(result.toTableModel());
            String stats = result.getAffectedRows() >= 0
                    ? "Rows affected: " + result.getAffectedRows() + " | Time: " + result.getExecutionTimeMs() + " ms"
                    : "Rows: " + result.getRowCount() + " | Time: " + result.getExecutionTimeMs() + " ms";
            statsLabel.setText(stats);
            lastExecutionError = "";
        } else {
            lastExecutionError = result.getErrorMessage();
            lastErrorField.setText(lastExecutionError);
            statsLabel.setText("Error | Time: " + result.getExecutionTimeMs() + " ms");
            JOptionPane.showMessageDialog(this, result.getErrorMessage(), "SQL Execution Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleExplain() {
        String sql = sqlEditor.getText().trim();
        if (SqlTextUtil.isBlank(sql)) {
            statusUpdater.accept("Nothing to explain. Enter or generate SQL first.");
            return;
        }
        setBusy(true, "Asking AI to explain the query...");
        TaskWorker.run(
                () -> {
                    try {
                        return controller.explainSql(sql, currentUser.getId());
                    } catch (GeminiService.GeminiException e) {
                        throw new RuntimeException(e);
                    }
                },
                explanation -> {
                    aiOutputArea.setText(explanation);
                    setBusy(false, "Explanation ready.");
                },
                error -> {
                    setBusy(false, "Explanation failed.");
                    showError(error);
                }
        );
    }

    private void handleOptimize() {
        String sql = sqlEditor.getText().trim();
        if (SqlTextUtil.isBlank(sql)) {
            statusUpdater.accept("Nothing to optimize. Enter or generate SQL first.");
            return;
        }
        setBusy(true, "Analyzing query for optimizations...");
        TaskWorker.run(
                () -> {
                    try {
                        return controller.optimizeSql(sql, currentUser.getId());
                    } catch (GeminiService.GeminiException e) {
                        throw new RuntimeException(e);
                    }
                },
                response -> {
                    aiOutputArea.setText("ORIGINAL QUERY:\n" + sql + "\n\n" + response);
                    setBusy(false, "Optimization suggestions ready.");
                },
                error -> {
                    setBusy(false, "Optimization failed.");
                    showError(error);
                }
        );
    }

    private void handleDebug() {
        String sql = sqlEditor.getText().trim();
        String errorMessage = lastErrorField.getText().trim();
        if (SqlTextUtil.isBlank(sql)) {
            statusUpdater.accept("Enter the SQL that produced the error first.");
            return;
        }
        if (SqlTextUtil.isBlank(errorMessage)) {
            errorMessage = JOptionPane.showInputDialog(this, "Paste the database error message:");
            if (SqlTextUtil.isBlank(errorMessage)) {
                statusUpdater.accept("Debug cancelled - no error message provided.");
                return;
            }
        }
        final String finalError = errorMessage;
        setBusy(true, "Debugging query...");
        TaskWorker.run(
                () -> {
                    try {
                        return controller.debugSql(sql, finalError, currentUser.getId());
                    } catch (GeminiService.GeminiException e) {
                        throw new RuntimeException(e);
                    }
                },
                response -> {
                    aiOutputArea.setText(response);
                    setBusy(false, "Debug analysis ready.");
                },
                error -> {
                    setBusy(false, "Debugging failed.");
                    showError(error);
                }
        );
    }

    private void handleCopy() {
        java.awt.datatransfer.StringSelection selection = new java.awt.datatransfer.StringSelection(sqlEditor.getText());
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, null);
        statusUpdater.accept("SQL copied to clipboard.");
    }

    private void handleSaveSql() {
        String sql = sqlEditor.getText();
        if (SqlTextUtil.isBlank(sql)) {
            statusUpdater.accept("Nothing to save.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("query.sql"));
        chooser.setFileFilter(new FileNameExtensionFilter("SQL Files", "sql"));
        int choice = chooser.showSaveDialog(this);
        if (choice == JFileChooser.APPROVE_OPTION) {
            try {
                exportService.exportSqlToFile(sql, chooser.getSelectedFile().toPath());
                statusUpdater.accept("SQL saved to " + chooser.getSelectedFile().getName());
            } catch (Exception ex) {
                showError(ex);
            }
        }
    }

    private void handleExportResults() {
        if (resultsTable.getRowCount() == 0) {
            statusUpdater.accept("No results to export.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("results.xlsx"));
        chooser.setFileFilter(new FileNameExtensionFilter("Excel Files", "xlsx"));
        int choice = chooser.showSaveDialog(this);
        if (choice == JFileChooser.APPROVE_OPTION) {
            try {
                Path dest = chooser.getSelectedFile().toPath();
                exportService.exportResultsToExcel(resultsTable.getModel(), dest);
                statusUpdater.accept("Results exported to " + dest.getFileName());
            } catch (Exception ex) {
                showError(ex);
            }
        }
    }

    private void handleClear() {
        promptField.setText("");
        sqlEditor.setText("");
        aiOutputArea.setText("");
        lastErrorField.setText("");
        resultsTable.setModel(new JTable().getModel());
        statsLabel.setText("Rows: 0 | Time: 0 ms");
        statusUpdater.accept("Cleared.");
    }

    /** Called by HistoryPanel when the user reopens a past entry. */
    public void loadFromHistory(QueryHistory history) {
        if (history.getPrompt() != null) promptField.setText(history.getPrompt());
        if (history.getGeneratedSql() != null) sqlEditor.setText(history.getGeneratedSql());
        if (history.getExplanation() != null) aiOutputArea.setText(history.getExplanation());
        else if (history.getOptimizedSql() != null) aiOutputArea.setText(history.getOptimizedSql());
        statusUpdater.accept("Loaded history entry #" + history.getId());
    }

    private void setBusy(boolean busy, String message) {
        if (busy) {
            spinner.start();
        } else {
            spinner.stop();
        }
        statusUpdater.accept(message);
    }

    private void showError(Throwable error) {
        JOptionPane.showMessageDialog(this, error.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }
}
