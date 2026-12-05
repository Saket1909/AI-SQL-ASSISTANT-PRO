package com.aisqlassistant.gui.components;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Lightweight SQL keyword autocomplete for a JTextArea/JTextPane editor.
 * Press Ctrl+Space to show suggestions matching the word currently being typed;
 * Enter/click accepts the highlighted suggestion.
 */
public class SqlAutoComplete {

    private static final List<String> SQL_KEYWORDS = Arrays.asList(
            "SELECT", "FROM", "WHERE", "AND", "OR", "NOT", "IN", "EXISTS", "JOIN",
            "INNER JOIN", "LEFT JOIN", "RIGHT JOIN", "ON", "GROUP BY", "ORDER BY",
            "HAVING", "LIMIT", "OFFSET", "INSERT INTO", "VALUES", "UPDATE", "SET",
            "DELETE FROM", "CREATE TABLE", "ALTER TABLE", "DROP TABLE", "PRIMARY KEY",
            "FOREIGN KEY", "REFERENCES", "DISTINCT", "COUNT", "SUM", "AVG", "MIN", "MAX",
            "AS", "LIKE", "BETWEEN", "IS NULL", "IS NOT NULL", "UNION", "CASE", "WHEN",
            "THEN", "ELSE", "END", "DESC", "ASC"
    );

    private final JTextArea editor;
    private final JPopupMenu popup = new JPopupMenu();

    public SqlAutoComplete(JTextArea editor) {
        this.editor = editor;
        attach();
    }

    private void attach() {
        editor.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_SPACE) {
                    showSuggestions();
                }
            }
        });
    }

    private void showSuggestions() {
        String currentWord = getCurrentWord();
        if (currentWord.isEmpty()) return;

        List<String> matches = SQL_KEYWORDS.stream()
                .filter(kw -> kw.toLowerCase().startsWith(currentWord.toLowerCase()))
                .collect(Collectors.toList());

        if (matches.isEmpty()) return;

        popup.removeAll();
        for (String match : matches) {
            JMenuItem item = new JMenuItem(match);
            item.addActionListener(e -> acceptSuggestion(currentWord, match));
            popup.add(item);
        }

        try {
            Rectangle caretPos = editor.modelToView2D(editor.getCaretPosition()).getBounds();
            popup.show(editor, caretPos.x, caretPos.y + caretPos.height);
        } catch (Exception ignored) {
            popup.setVisible(false);
        }
    }

    private String getCurrentWord() {
        try {
            int caret = editor.getCaretPosition();
            String text = editor.getText(0, caret);
            int start = caret;
            while (start > 0 && Character.isLetter(text.charAt(start - 1))) {
                start--;
            }
            return text.substring(start);
        } catch (Exception e) {
            return "";
        }
    }

    private void acceptSuggestion(String currentWord, String suggestion) {
        try {
            int caret = editor.getCaretPosition();
            int start = caret - currentWord.length();
            editor.getDocument().remove(start, currentWord.length());
            editor.getDocument().insertString(start, suggestion, null);
        } catch (Exception ignored) {
        }
        popup.setVisible(false);
    }
}
