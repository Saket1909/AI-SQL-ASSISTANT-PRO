package com.aisqlassistant.gui;

import com.aisqlassistant.controller.SqlController;
import com.aisqlassistant.gui.components.TaskWorker;
import com.aisqlassistant.services.GeminiService;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

/**
 * SQL Learning Mode: user picks a difficulty level and Gemini generates
 * practice questions with expected answers, letting learners self-test.
 */
public class LearningModePanel extends JPanel {

    private final Consumer<String> statusUpdater;
    private final SqlController controller = new SqlController();

    private final JComboBox<String> difficultyBox = new JComboBox<>(new String[]{"Beginner", "Intermediate", "Advanced"});
    private final JTextArea questionsArea = new JTextArea();

    public LearningModePanel(Consumer<String> statusUpdater) {
        this.statusUpdater = statusUpdater;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        top.add(new JLabel("Difficulty:"));
        top.add(difficultyBox);
        JButton generateButton = new JButton("Generate Practice Questions");
        generateButton.addActionListener(e -> generateQuestions());
        top.add(generateButton);
        add(top, BorderLayout.NORTH);

        questionsArea.setEditable(false);
        questionsArea.setLineWrap(true);
        questionsArea.setWrapStyleWord(true);
        questionsArea.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        add(new JScrollPane(questionsArea), BorderLayout.CENTER);
    }

    private void generateQuestions() {
        String difficulty = (String) difficultyBox.getSelectedItem();
        statusUpdater.accept("Generating " + difficulty + " practice questions...");
        TaskWorker.run(
                () -> {
                    try {
                        return controller.generateLearningQuestions(difficulty);
                    } catch (GeminiService.GeminiException e) {
                        throw new RuntimeException(e);
                    }
                },
                questions -> {
                    questionsArea.setText(questions);
                    statusUpdater.accept("Practice questions ready.");
                },
                error -> {
                    statusUpdater.accept("Failed to generate questions.");
                    JOptionPane.showMessageDialog(this, error.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
        );
    }
}
