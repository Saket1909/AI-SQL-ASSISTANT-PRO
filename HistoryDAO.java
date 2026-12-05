package com.aisqlassistant.database;

import com.aisqlassistant.model.QueryHistory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data access object for the `history` table: saves every AI action
 * (generate / explain / optimize / debug / execute) and supports
 * searching, deleting, and reopening past entries.
 */
public class HistoryDAO {

    private final DatabaseManager dbManager = DatabaseManager.getInstance();

    public void save(QueryHistory h) {
        String sql = """
            INSERT INTO history
                (user_id, prompt, generated_sql, optimized_sql, explanation, action_type, execution_time, is_favorite)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, h.getUserId());
            stmt.setString(2, h.getPrompt());
            stmt.setString(3, h.getGeneratedSql());
            stmt.setString(4, h.getOptimizedSql());
            stmt.setString(5, h.getExplanation());
            stmt.setString(6, h.getActionType() != null ? h.getActionType().name() : null);
            stmt.setLong(7, h.getExecutionTimeMs());
            stmt.setBoolean(8, h.isFavorite());
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Failed to save history entry: " + e.getMessage());
        }
    }

    public List<QueryHistory> findAllForUser(int userId) {
        List<QueryHistory> result = new ArrayList<>();
        String sql = "SELECT * FROM history WHERE user_id = ? ORDER BY created_at DESC";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Failed to load history: " + e.getMessage());
        }
        return result;
    }

    public List<QueryHistory> search(int userId, String keyword) {
        List<QueryHistory> result = new ArrayList<>();
        String sql = """
            SELECT * FROM history
            WHERE user_id = ? AND (prompt LIKE ? OR generated_sql LIKE ?)
            ORDER BY created_at DESC
            """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            String like = "%" + keyword + "%";
            stmt.setString(2, like);
            stmt.setString(3, like);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Failed to search history: " + e.getMessage());
        }
        return result;
    }

    public boolean delete(int historyId) {
        String sql = "DELETE FROM history WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, historyId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Failed to delete history entry: " + e.getMessage());
            return false;
        }
    }

    public void toggleFavorite(int historyId, boolean favorite) {
        String sql = "UPDATE history SET is_favorite = ? WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setBoolean(1, favorite);
            stmt.setInt(2, historyId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Failed to update favorite flag: " + e.getMessage());
        }
    }

    private QueryHistory mapRow(ResultSet rs) throws SQLException {
        QueryHistory h = new QueryHistory();
        h.setId(rs.getInt("id"));
        h.setUserId(rs.getInt("user_id"));
        h.setPrompt(rs.getString("prompt"));
        h.setGeneratedSql(rs.getString("generated_sql"));
        h.setOptimizedSql(rs.getString("optimized_sql"));
        h.setExplanation(rs.getString("explanation"));
        String actionType = rs.getString("action_type");
        if (actionType != null) {
            try {
                h.setActionType(QueryHistory.ActionType.valueOf(actionType));
            } catch (IllegalArgumentException ignored) { }
        }
        h.setExecutionTimeMs(rs.getLong("execution_time"));
        h.setFavorite(rs.getBoolean("is_favorite"));
        h.setCreatedAt(rs.getTimestamp("created_at"));
        return h;
    }
}
