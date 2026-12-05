package com.aisqlassistant.utils;

/**
 * Small helpers for cleaning up SQL text, e.g. text returned by Gemini
 * often comes wrapped in Markdown code fences ("```sql ... ```").
 */
public final class SqlTextUtil {

    private SqlTextUtil() { }

    public static String stripMarkdownFences(String text) {
        if (text == null) return "";
        String cleaned = text.trim();
        cleaned = cleaned.replaceAll("(?i)^```sql", "");
        cleaned = cleaned.replaceAll("^```", "");
        cleaned = cleaned.replaceAll("```$", "");
        return cleaned.trim();
    }

    public static boolean isSelectStatement(String sql) {
        if (sql == null) return false;
        return sql.trim().toUpperCase().startsWith("SELECT");
    }

    public static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
