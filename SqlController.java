package com.aisqlassistant.controller;

import com.aisqlassistant.database.HistoryDAO;
import com.aisqlassistant.model.QueryHistory;
import com.aisqlassistant.model.QueryResult;
import com.aisqlassistant.model.TableInfo;
import com.aisqlassistant.services.GeminiService;
import com.aisqlassistant.services.PromptBuilder;
import com.aisqlassistant.services.SqlExecutorService;
import com.aisqlassistant.utils.SqlTextUtil;

import java.util.List;

/**
 * Central controller for all AI SQL Assistant features. The GUI layer calls
 * these methods (from background SwingWorker threads) instead of talking to
 * services/DAOs directly, keeping UI and business logic separated.
 */
public class SqlController {

    private final GeminiService geminiService = new GeminiService();
    private final SqlExecutorService executorService = new SqlExecutorService();
    private final HistoryDAO historyDAO = new HistoryDAO();

    public String generateSql(String naturalLanguagePrompt, String schemaContext, int userId) throws GeminiService.GeminiException {
        String prompt = PromptBuilder.buildGeneratePrompt(naturalLanguagePrompt, schemaContext);
        String rawResponse = geminiService.ask(prompt);
        String sql = SqlTextUtil.stripMarkdownFences(rawResponse);

        QueryHistory history = new QueryHistory();
        history.setUserId(userId);
        history.setPrompt(naturalLanguagePrompt);
        history.setGeneratedSql(sql);
        history.setActionType(QueryHistory.ActionType.GENERATE);
        historyDAO.save(history);

        return sql;
    }

    public String explainSql(String sql, int userId) throws GeminiService.GeminiException {
        String prompt = PromptBuilder.buildExplainPrompt(sql);
        String explanation = geminiService.ask(prompt);

        QueryHistory history = new QueryHistory();
        history.setUserId(userId);
        history.setPrompt(sql);
        history.setExplanation(explanation);
        history.setActionType(QueryHistory.ActionType.EXPLAIN);
        historyDAO.save(history);

        return explanation;
    }

    /** Returns the raw Gemini optimization response (caller parses OPTIMIZED_SQL/REASONING/ESTIMATED_IMPROVEMENT sections). */
    public String optimizeSql(String sql, int userId) throws GeminiService.GeminiException {
        String prompt = PromptBuilder.buildOptimizePrompt(sql);
        String response = geminiService.ask(prompt);

        QueryHistory history = new QueryHistory();
        history.setUserId(userId);
        history.setPrompt(sql);
        history.setOptimizedSql(response);
        history.setActionType(QueryHistory.ActionType.OPTIMIZE);
        historyDAO.save(history);

        return response;
    }

    /** Returns the raw Gemini debug response (caller parses ISSUE/MISTAKE_LOCATION/CORRECTED_SQL sections). */
    public String debugSql(String sql, String errorMessage, int userId) throws GeminiService.GeminiException {
        String prompt = PromptBuilder.buildDebugPrompt(sql, errorMessage);
        String response = geminiService.ask(prompt);

        QueryHistory history = new QueryHistory();
        history.setUserId(userId);
        history.setPrompt(sql + "\n-- ERROR: " + errorMessage);
        history.setExplanation(response);
        history.setActionType(QueryHistory.ActionType.DEBUG);
        historyDAO.save(history);

        return response;
    }

    public QueryResult executeSql(String sql, int userId) {
        QueryResult result = executorService.execute(sql);

        QueryHistory history = new QueryHistory();
        history.setUserId(userId);
        history.setPrompt(sql);
        history.setActionType(QueryHistory.ActionType.EXECUTE);
        history.setExecutionTimeMs(result.getExecutionTimeMs());
        historyDAO.save(history);

        return result;
    }

    public String getSchemaAdvice(List<TableInfo> tables) throws GeminiService.GeminiException {
        StringBuilder schemaDescription = new StringBuilder();
        for (TableInfo table : tables) {
            schemaDescription.append("Table ").append(table.getTableName()).append(": ");
            for (TableInfo.ColumnInfo col : table.getColumns()) {
                schemaDescription.append(col.name).append(" (").append(col.dataType).append(") ");
            }
            schemaDescription.append("\n");
        }
        String prompt = PromptBuilder.buildSchemaAdvicePrompt(schemaDescription.toString());
        return geminiService.ask(prompt);
    }

    public String generateLearningQuestions(String difficulty) throws GeminiService.GeminiException {
        String prompt = PromptBuilder.buildLearningPrompt(difficulty);
        return geminiService.ask(prompt);
    }

    public List<QueryHistory> loadHistory(int userId) {
        return historyDAO.findAllForUser(userId);
    }

    public List<QueryHistory> searchHistory(int userId, String keyword) {
        return historyDAO.search(userId, keyword);
    }

    public boolean deleteHistory(int historyId) {
        return historyDAO.delete(historyId);
    }

    /** Builds a compact textual description of the schema, used as AI context for SQL generation. */
    public String buildSchemaContext(List<TableInfo> tables) {
        StringBuilder sb = new StringBuilder();
        for (TableInfo table : tables) {
            sb.append(table.getTableName()).append("(");
            for (int i = 0; i < table.getColumns().size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(table.getColumns().get(i).name);
            }
            sb.append(")\n");
        }
        return sb.toString();
    }
}
