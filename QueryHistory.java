package com.aisqlassistant.model;

import java.sql.Timestamp;

/**
 * Represents a single recorded action in the query history: a natural-language
 * prompt together with whatever the AI produced (generated SQL, optimized SQL,
 * an explanation, or a debug fix) and how long execution took, if applicable.
 */
public class QueryHistory {

    public enum ActionType {
        GENERATE, EXPLAIN, OPTIMIZE, DEBUG, EXECUTE
    }

    private int id;
    private int userId;
    private String prompt;
    private String generatedSql;
    private String optimizedSql;
    private String explanation;
    private ActionType actionType;
    private long executionTimeMs;
    private boolean favorite;
    private Timestamp createdAt;

    public QueryHistory() { }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getPrompt() { return prompt; }
    public void setPrompt(String prompt) { this.prompt = prompt; }

    public String getGeneratedSql() { return generatedSql; }
    public void setGeneratedSql(String generatedSql) { this.generatedSql = generatedSql; }

    public String getOptimizedSql() { return optimizedSql; }
    public void setOptimizedSql(String optimizedSql) { this.optimizedSql = optimizedSql; }

    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }

    public ActionType getActionType() { return actionType; }
    public void setActionType(ActionType actionType) { this.actionType = actionType; }

    public long getExecutionTimeMs() { return executionTimeMs; }
    public void setExecutionTimeMs(long executionTimeMs) { this.executionTimeMs = executionTimeMs; }

    public boolean isFavorite() { return favorite; }
    public void setFavorite(boolean favorite) { this.favorite = favorite; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    /** Short label used in history list/table views. */
    public String getSummary() {
        if (prompt == null) return "(no prompt)";
        return prompt.length() > 60 ? prompt.substring(0, 57) + "..." : prompt;
    }
}
