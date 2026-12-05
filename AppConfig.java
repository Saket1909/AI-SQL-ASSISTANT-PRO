package com.aisqlassistant.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.FileInputStream;
import java.io.File;
import java.util.Properties;

/**
 * Loads application configuration (DB credentials, Gemini API key, theme) from
 * config.properties. Looks first for an external file next to the jar so users
 * can edit settings without rebuilding, then falls back to the bundled resource.
 *
 * Never hardcode secrets in source code - everything sensitive lives here.
 */
public final class AppConfig {

    private static final String CONFIG_FILE_NAME = "config.properties";
    private static AppConfig instance;

    private final Properties properties = new Properties();

    private AppConfig() {
        load();
    }

    public static synchronized AppConfig getInstance() {
        if (instance == null) {
            instance = new AppConfig();
        }
        return instance;
    }

    private void load() {
        // 1. Try external file in the working directory (allows editing after packaging)
        File external = new File(CONFIG_FILE_NAME);
        if (external.exists()) {
            try (InputStream in = new FileInputStream(external)) {
                properties.load(in);
                return;
            } catch (IOException e) {
                System.err.println("Failed to load external config.properties: " + e.getMessage());
            }
        }

        // 2. Fall back to the bundled resource inside the jar
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream(CONFIG_FILE_NAME)) {
            if (in != null) {
                properties.load(in);
            } else {
                System.err.println("config.properties not found on classpath. Using defaults.");
            }
        } catch (IOException e) {
            System.err.println("Failed to load bundled config.properties: " + e.getMessage());
        }
    }

    public String get(String key) {
        return properties.getProperty(key);
    }

    public String get(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }

    public String getDbUrl() { return get("db.url"); }
    public String getDbUsername() { return get("db.username"); }
    public String getDbPassword() { return get("db.password"); }

    public String getGeminiApiKey() { return get("gemini.api.key"); }
    public String getGeminiModel() { return get("gemini.model", "gemini-2.5-flash"); }
    public String getGeminiApiUrl() { return get("gemini.api.url", "https://generativelanguage.googleapis.com/v1beta/models"); }

    public boolean isDarkTheme() {
        return "dark".equalsIgnoreCase(get("app.theme", "dark"));
    }

    public void setTheme(String theme) {
        properties.setProperty("app.theme", theme);
    }
}
