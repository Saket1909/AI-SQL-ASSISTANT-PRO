package com.aisqlassistant.gui;

import com.aisqlassistant.controller.SqlController;
import com.aisqlassistant.database.SchemaDAO;
import com.aisqlassistant.gui.components.TaskWorker;
import com.aisqlassistant.model.TableInfo;
import com.aisqlassistant.services.GeminiService;

import javax.swing.*;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

/**
 * Database Explorer: shows live schema (tables, columns, primary/foreign
 * keys) read via JDBC metadata, and offers an AI Schema Assistant that
 * suggests normalization, indexing, and naming improvements.
 */
public class SchemaExplorerPanel extends JPanel {

    private final Consumer<String> statusUpdater;
    private final SchemaDAO schemaDAO = new SchemaDAO();
    private final SqlController controller = new SqlController();

    private final DefaultMutableTreeNode rootNode = new DefaultMutableTreeNode("Database");
    private final JTree schemaTree = new JTree(new DefaultTreeModel(rootNode));
    private final JTextArea adviceArea = new JTextArea();
    private List<TableInfo> loadedTables;

    public SchemaExplorerPanel(Consumer<String> statusUpdater) {
        this.statusUpdater = statusUpdater;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setResizeWeight(0.4);

        JPanel treePanel = new JPanel(new BorderLayout(6, 6));
        treePanel.setBorder(BorderFactory.createTitledBorder("Schema"));
        treePanel.add(new JScrollPane(schemaTree), BorderLayout.CENTER);
        JButton refreshButton = new JButton("Refresh Schema");
        refreshButton.addActionListener(e -> loadSchema());
        treePanel.add(refreshButton, BorderLayout.SOUTH);
        split.setLeftComponent(treePanel);

        JPanel advicePanel = new JPanel(new BorderLayout(6, 6));
        advicePanel.setBorder(BorderFactory.createTitledBorder("AI Schema Assistant"));
        adviceArea.setEditable(false);
        adviceArea.setLineWrap(true);
        adviceArea.setWrapStyleWord(true);
        advicePanel.add(new JScrollPane(adviceArea), BorderLayout.CENTER);
        JButton adviceButton = new JButton("Get AI Suggestions");
        adviceButton.addActionListener(e -> requestAdvice());
        advicePanel.add(adviceButton, BorderLayout.SOUTH);
        split.setRightComponent(advicePanel);

        add(split, BorderLayout.CENTER);

        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentShown(java.awt.event.ComponentEvent e) {
                if (loadedTables == null) loadSchema();
            }
        });
    }

    private void loadSchema() {
        statusUpdater.accept("Loading database schema...");
        TaskWorker.run(
                schemaDAO::loadSchema,
                this::populateTree,
                error -> {
                    statusUpdater.accept("Failed to load schema.");
                    JOptionPane.showMessageDialog(this, error.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
                }
        );
    }

    private void populateTree(List<TableInfo> tables) {
        this.loadedTables = tables;
        rootNode.removeAllChildren();
        for (TableInfo table : tables) {
            DefaultMutableTreeNode tableNode = new DefaultMutableTreeNode(table.getTableName());
            for (TableInfo.ColumnInfo col : table.getColumns()) {
                tableNode.add(new DefaultMutableTreeNode(col.toString()));
            }
            rootNode.add(tableNode);
        }
        ((DefaultTreeModel) schemaTree.getModel()).reload();
        for (int i = 0; i < schemaTree.getRowCount(); i++) {
            schemaTree.expandRow(i);
        }
        statusUpdater.accept("Schema loaded: " + tables.size() + " table(s).");
    }

    private void requestAdvice() {
        if (loadedTables == null || loadedTables.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Load the schema first.");
            return;
        }
        statusUpdater.accept("Requesting AI schema suggestions...");
        TaskWorker.run(
                () -> {
                    try {
                        return controller.getSchemaAdvice(loadedTables);
                    } catch (GeminiService.GeminiException e) {
                        throw new RuntimeException(e);
                    }
                },
                advice -> {
                    adviceArea.setText(advice);
                    statusUpdater.accept("AI schema suggestions ready.");
                },
                error -> {
                    statusUpdater.accept("Failed to get schema suggestions.");
                    JOptionPane.showMessageDialog(this, error.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
        );
    }
}
