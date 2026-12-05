# AI SQL Assistant Pro

An AI-powered desktop database assistant built with **Java 21**, **Swing (FlatLaf)**, **MySQL**, and the **Google Gemini API**. It goes beyond a simple "text-to-SQL" generator — it can generate, execute, explain, optimize, and debug SQL queries, browse your database schema, and even generate SQL practice questions for learning.

Built as a portfolio project for **Software Development Engineer**, **Production Support**, and **Tech Operations** internship applications.

---

## Features

| Feature | Description |
|---|---|
| **Login / Registration** | Secure account system with salted, hashed passwords stored in MySQL |
| **AI SQL Generator** | Converts plain English into MySQL queries using Gemini |
| **Query Execution** | Runs SQL via JDBC, shows results in a table, execution time, and row counts |
| **AI Explain** | Beginner-friendly breakdown of what a query does |
| **AI Optimizer** | Suggests indexes, JOIN rewrites, EXISTS vs IN, and rewrites the query |
| **AI Debugger** | Paste a SQL error and get root cause + a corrected query |
| **Query History** | Every action is saved and searchable; reopen or delete past entries |
| **Database Explorer** | Live schema tree: tables, columns, primary keys, foreign keys |
| **AI Schema Assistant** | Suggests normalization, indexing, and naming improvements |
| **Learning Mode** | Beginner / Intermediate / Advanced SQL practice questions |
| **Export** | History to CSV, SQL to `.sql`, results to Excel (`.xlsx`) |
| **Dark Mode** | Toggle between FlatLaf dark and light themes at runtime |
| **Autocomplete** | Ctrl+Space in the SQL editor suggests SQL keywords |

All Gemini API calls run on background threads (`SwingWorker`), so the UI never freezes while waiting on the network.

---

## Tech Stack

- **Language:** Java 21
- **Build Tool:** Maven
- **GUI:** Java Swing + FlatLaf
- **Database:** MySQL (via JDBC)
- **AI:** Google Gemini API
- **Libraries:** Gson, Apache POI, OpenCSV
- **Architecture:** MVC-style layering (`gui` → `controller` → `services`/`database` → `model`), SOLID principles

---

## Project Structure

```
AI-SQL-Assistant-Pro/
├── pom.xml
├── README.md
└── src/main/
    ├── java/com/aisqlassistant/
    │   ├── Main.java                     Application entry point
    │   ├── config/
    │   │   └── AppConfig.java            Loads config.properties safely
    │   ├── controller/
    │   │   ├── AuthController.java       Login/registration orchestration
    │   │   └── SqlController.java        Generate/Explain/Optimize/Debug/Execute orchestration
    │   ├── database/
    │   │   ├── DatabaseManager.java      JDBC connection factory
    │   │   ├── UserDAO.java              User persistence
    │   │   ├── HistoryDAO.java           Query history persistence
    │   │   └── SchemaDAO.java            Live schema introspection
    │   ├── services/
    │   │   ├── GeminiService.java        Gemini HTTP API client
    │   │   ├── PromptBuilder.java        All AI prompt templates
    │   │   ├── SqlExecutorService.java   JDBC query execution
    │   │   └── ExportService.java        CSV / .sql / Excel export
    │   ├── model/
    │   │   ├── User.java
    │   │   ├── QueryHistory.java
    │   │   ├── QueryResult.java
    │   │   └── TableInfo.java
    │   ├── gui/
    │   │   ├── LoginFrame.java
    │   │   ├── RegisterDialog.java
    │   │   ├── MainFrame.java            Sidebar navigation + status bar + theme toggle
    │   │   ├── SqlAssistantPanel.java    Main dashboard
    │   │   ├── HistoryPanel.java
    │   │   ├── SchemaExplorerPanel.java
    │   │   ├── LearningModePanel.java
    │   │   ├── SettingsPanel.java
    │   │   └── components/
    │   │       ├── TaskWorker.java       Generic SwingWorker wrapper
    │   │       ├── LoadingSpinner.java   Animated "AI thinking" indicator
    │   │       └── SqlAutoComplete.java  SQL keyword autocomplete
    │   └── utils/
    │       ├── PasswordUtil.java         Salted hashing + strength validation
    │       └── SqlTextUtil.java
    └── resources/
        ├── config.properties            Configuration template (no real secrets)
        └── schema.sql                    Database + sample Employee schema
```

---

## Setup Guide

### 1. Prerequisites

- Java 21 (JDK)
- Maven 3.9+
- MySQL 8.x running locally (or reachable)
- A Google Gemini API key (free tier available)

### 2. MySQL Setup

1. Start your MySQL server.
2. Run the provided script to create the database, application tables, and a sample `Employee`/`Department` dataset:

   ```bash
   mysql -u root -p < src/main/resources/schema.sql
   ```

   This creates:
   - `ai_sql_assistant` database
   - `users` and `history` tables (application data)
   - `Employee` and `Department` tables (sample data to try the assistant on immediately)

### 3. Gemini API Setup

1. Go to <https://aistudio.google.com/app/apikey> and create a free API key.
2. Copy `src/main/resources/config.properties` (or edit it directly) and set:

   ```properties
   gemini.api.key=YOUR_KEY_HERE
   db.username=root
   db.password=YOUR_MYSQL_PASSWORD
   ```

   You can also edit these values later from the in-app **Settings** screen — they're written to a `config.properties` file next to the built jar, so secrets never need to live in source control.

### 4. Build and Run

```bash
mvn clean package
java -jar target/ai-sql-assistant-pro.jar
```

The Maven Shade plugin bundles all dependencies (FlatLaf, MySQL driver, Gson, POI, OpenCSV) into a single runnable jar.

### 5. First Use

1. Register a new account on the login screen.
2. Log in.
3. On the **SQL Assistant** tab, try: `Show all employees earning more than 50000` → click **Generate SQL** → **Execute**.
4. Explore **Explain**, **Optimize**, and **Debug** on any query.
5. Check **Query History**, **Database Explorer**, and **Learning Mode** from the sidebar.

---

## Error Handling

The app handles and surfaces clear messages for:

- Database unreachable / wrong credentials
- Gemini API timeout, rate limiting, or missing/invalid API key
- Invalid or failing SQL (syntax errors, constraint violations, missing columns)
- Empty input fields
- General network failures

---

## Future Scope

- Support for PostgreSQL / SQL Server via a pluggable JDBC abstraction
- Query plan (`EXPLAIN`) visualization alongside AI optimization suggestions
- Role-based access control (admin vs read-only users)
- Streaming Gemini responses for faster perceived feedback
- Encrypted local storage of API keys instead of plaintext `config.properties`
- Automated test suite (JUnit + Testcontainers for MySQL integration tests)

---

## Notes

- Passwords are never stored in plaintext — they use a per-user random salt plus a stretched SHA-256 hash.
- The Gemini API key is never hardcoded; it's always read from `config.properties`, editable from the Settings screen.
- All long-running work (AI calls, SQL execution) runs off the Swing Event Dispatch Thread via `SwingWorker`, so the interface stays responsive.
