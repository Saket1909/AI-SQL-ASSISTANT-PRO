package com.aisqlassistant.gui.components;

import javax.swing.SwingWorker;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Generic background task runner built on SwingWorker so that every
 * long-running operation (Gemini API calls, JDBC execution) happens off the
 * Event Dispatch Thread. The GUI must never freeze while waiting on the
 * network or the database.
 *
 * Usage:
 * <pre>
 *   TaskWorker.run(
 *       () -> controller.generateSql(prompt, schema, userId), // background work
 *       result -> sqlEditor.setText(result),                  // onSuccess (EDT)
 *       error -> showError(error.getMessage())                // onError (EDT)
 *   );
 * </pre>
 */
public final class TaskWorker<T> extends SwingWorker<T, Void> {

    private final Supplier<T> backgroundTask;
    private final Consumer<T> onSuccess;
    private final Consumer<Throwable> onError;

    private TaskWorker(Supplier<T> backgroundTask, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        this.backgroundTask = backgroundTask;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    public static <T> TaskWorker<T> run(Supplier<T> backgroundTask, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        TaskWorker<T> worker = new TaskWorker<>(backgroundTask, onSuccess, onError);
        worker.execute();
        return worker;
    }

    @Override
    protected T doInBackground() {
        return backgroundTask.get();
    }

    @Override
    protected void done() {
        try {
            T result = get();
            if (onSuccess != null) onSuccess.accept(result);
        } catch (Exception e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            if (onError != null) onError.accept(cause);
        }
    }
}
