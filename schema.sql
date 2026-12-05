-- ============================================================
-- AI SQL Assistant Pro - Database Setup Script
-- Run this once in MySQL before starting the application.
-- ============================================================

CREATE DATABASE IF NOT EXISTS ai_sql_assistant
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE ai_sql_assistant;

-- ------------------------------------------------------------
-- Application user accounts
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    salt          VARCHAR(64)  NOT NULL,
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ------------------------------------------------------------
-- Query history (every generate / explain / optimize / debug action)
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS history (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    user_id        INT NOT NULL,
    prompt         TEXT,
    generated_sql  TEXT,
    optimized_sql  TEXT,
    explanation    TEXT,
    action_type    VARCHAR(30),
    execution_time BIGINT DEFAULT 0,
    is_favorite    BOOLEAN DEFAULT FALSE,
    created_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- ------------------------------------------------------------
-- Sample "Employee" database so the app is usable immediately
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS Department (
    DepartmentId   INT AUTO_INCREMENT PRIMARY KEY,
    DepartmentName VARCHAR(100) NOT NULL
);

CREATE TABLE IF NOT EXISTS Employee (
    EmployeeId   INT AUTO_INCREMENT PRIMARY KEY,
    FirstName    VARCHAR(50) NOT NULL,
    LastName     VARCHAR(50) NOT NULL,
    Email        VARCHAR(100) UNIQUE,
    Salary       DECIMAL(10,2) NOT NULL,
    DepartmentId INT,
    HireDate     DATE,
    FOREIGN KEY (DepartmentId) REFERENCES Department(DepartmentId)
);

INSERT INTO Department (DepartmentName) VALUES
    ('Engineering'), ('Sales'), ('Human Resources'), ('Finance')
ON DUPLICATE KEY UPDATE DepartmentName = VALUES(DepartmentName);

INSERT INTO Employee (FirstName, LastName, Email, Salary, DepartmentId, HireDate) VALUES
    ('Alice',  'Johnson', 'alice.johnson@example.com',  95000, 1, '2021-03-14'),
    ('Bob',    'Smith',   'bob.smith@example.com',      62000, 2, '2020-07-01'),
    ('Carla',  'Diaz',    'carla.diaz@example.com',     58000, 3, '2019-11-23'),
    ('David',  'Lee',     'david.lee@example.com',      88000, 1, '2022-01-10'),
    ('Emma',   'Brown',   'emma.brown@example.com',     71000, 4, '2018-05-30'),
    ('Farhan', 'Ali',     'farhan.ali@example.com',     54000, 2, '2023-02-18'),
    ('Grace',  'Kim',     'grace.kim@example.com',      99000, 1, '2017-09-05'),
    ('Henry',  'Wolfe',   'henry.wolfe@example.com',    47000, 3, '2024-04-01');
