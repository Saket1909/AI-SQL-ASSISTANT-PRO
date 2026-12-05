package com.aisqlassistant.services;

/**
 * Builds the exact prompt text sent to Gemini for each AI feature.
 * Keeping all prompt engineering in one place makes it easy to tune wording
 * without hunting through UI/controller code.
 */
public final class PromptBuilder {

    private PromptBuilder() { }

    public static String buildGeneratePrompt(String naturalLanguageRequest, String schemaContext) {
        return """
            You are an expert MySQL developer. Convert the following natural language request
            into a single, correct, efficient MySQL SQL statement.

            Database schema for context:
            %s

            Request: "%s"

            Rules:
            - Return ONLY the SQL statement, no explanation, no markdown fences, no commentary.
            - Use standard MySQL syntax.
            - End the statement with a semicolon.
            """.formatted(schemaContext, naturalLanguageRequest);
    }

    public static String buildExplainPrompt(String sql) {
        return """
            You are a friendly SQL teacher explaining a query to a beginner.
            Explain the following SQL query in plain, beginner-friendly English.

            SQL:
            %s

            Structure your explanation with these sections:
            1. What the query does (one sentence summary)
            2. Which table(s) are used
            3. Which conditions/filters are applied
            4. Estimated complexity (Simple / Moderate / Complex) and why
            5. What kind of output to expect

            Keep it clear and avoid unnecessary jargon.
            """.formatted(sql);
    }

    public static String buildOptimizePrompt(String sql) {
        return """
            You are a senior database performance engineer. Analyze the following SQL query
            and suggest concrete performance improvements.

            SQL:
            %s

            Cover, where applicable:
            - Missing indexes and which columns should be indexed
            - Problems with the WHERE clause
            - Unnecessary SELECT * usage
            - Opportunities to replace nested subqueries with JOINs
            - Whether EXISTS should replace IN
            - Risk of full table scans
            - Whether a LIMIT should be added

            Respond in exactly this format:

            OPTIMIZED_SQL:
            <the rewritten, optimized SQL statement, nothing else on this section>

            REASONING:
            <bullet-point explanation of why the optimized version is faster>

            ESTIMATED_IMPROVEMENT:
            <a short estimate, e.g. "~40%% faster on tables over 100k rows due to index usage">
            """.formatted(sql);
    }

    public static String buildDebugPrompt(String sql, String errorMessage) {
        return """
            You are an expert SQL debugger. A user ran the following SQL query and got an error.

            SQL:
            %s

            Database error message:
            %s

            Respond in exactly this format:

            ISSUE:
            <plain-English explanation of what caused the error>

            MISTAKE_LOCATION:
            <the specific part of the query that is wrong>

            CORRECTED_SQL:
            <the fixed, working SQL statement, nothing else on this section>
            """.formatted(sql, errorMessage);
    }

    public static String buildSchemaAdvicePrompt(String schemaDescription) {
        return """
            You are a database architecture consultant. Review the following schema
            and suggest improvements.

            Schema:
            %s

            Cover:
            - Normalization issues (if any)
            - Missing indexes
            - Table/column naming suggestions
            - Possible missing relationships (foreign keys) between tables

            Keep the response concise and organized under clear headings.
            """.formatted(schemaDescription);
    }

    public static String buildLearningPrompt(String difficulty) {
        return """
            You are a SQL instructor creating practice material for a %s level student.

            Generate exactly 3 practice questions. For each question provide:
            - Question: a realistic scenario/task description
            - Expected Answer: the correct SQL query
            - Difficulty: %s

            Use a generic "Employee(EmployeeId, FirstName, LastName, Email, Salary, DepartmentId, HireDate)"
            and "Department(DepartmentId, DepartmentName)" schema for the questions.

            Format each question clearly numbered 1, 2, 3 with the three fields above.
            """.formatted(difficulty, difficulty);
    }
}
