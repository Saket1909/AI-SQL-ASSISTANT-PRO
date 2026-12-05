package com.aisqlassistant.services;

import com.aisqlassistant.config.AppConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Wraps all communication with the Google Gemini API. Every AI capability in
 * the app (SQL generation, explanation, optimization, debugging, schema
 * advice, and learning-mode question generation) funnels through
 * {@link #ask(String)}, which sends a single prompt and returns Gemini's
 * plain-text answer.
 *
 * Callers are expected to invoke this from a background thread
 * (see {@link com.aisqlassistant.gui.components.GeminiWorker}) so the Swing
 * event dispatch thread never blocks on network I/O.
 */
public class GeminiService {

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    private final AppConfig config = AppConfig.getInstance();

    /**
     * Sends a prompt to Gemini and returns the generated text.
     * Throws GeminiException with a user-friendly message on any failure
     * (missing API key, network failure, timeout, malformed response, etc).
     */
    public String ask(String prompt) throws GeminiException {
        String apiKey = config.getGeminiApiKey();
        if (apiKey == null || apiKey.isBlank() || apiKey.equals("your_gemini_api_key_here")) {
            throw new GeminiException("Gemini API key is not configured. Set it in Settings or config.properties.");
        }

        String url = config.getGeminiApiUrl() + "/" + config.getGeminiModel() + ":generateContent?key=" + apiKey;

        JsonObject textPart = new JsonObject();
        textPart.addProperty("text", prompt);

        JsonArray parts = new JsonArray();
        parts.add(textPart);

        JsonObject content = new JsonObject();
        content.add("parts", parts);

        JsonArray contents = new JsonArray();
        contents.add(content);

        JsonObject body = new JsonObject();
        body.add("contents", contents);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 429) {
                throw new GeminiException("Gemini rate limit reached. Please wait a moment and try again.");
            }
            if (response.statusCode() >= 400) {
                throw new GeminiException("Gemini API returned an error (HTTP " + response.statusCode() + "): "
                        + extractErrorMessage(response.body()));
            }

            return extractText(response.body());

        } catch (java.net.http.HttpTimeoutException e) {
            throw new GeminiException("Gemini API request timed out. Check your network connection and try again.");
        } catch (IOException e) {
            throw new GeminiException("Network failure while contacting Gemini API: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new GeminiException("Request was interrupted.");
        }
    }

    private String extractText(String responseBody) throws GeminiException {
        try {
            JsonObject root = JsonParser.parseString(responseBody).getAsJsonObject();
            JsonArray candidates = root.getAsJsonArray("candidates");
            if (candidates == null || candidates.isEmpty()) {
                throw new GeminiException("Gemini returned no candidates. The response may have been blocked by safety filters.");
            }
            JsonObject firstCandidate = candidates.get(0).getAsJsonObject();
            JsonObject candidateContent = firstCandidate.getAsJsonObject("content");
            JsonArray parts = candidateContent.getAsJsonArray("parts");
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.size(); i++) {
                JsonObject part = parts.get(i).getAsJsonObject();
                if (part.has("text")) {
                    sb.append(part.get("text").getAsString());
                }
            }
            return sb.toString().trim();
        } catch (Exception e) {
            throw new GeminiException("Failed to parse Gemini response: " + e.getMessage());
        }
    }

    private String extractErrorMessage(String responseBody) {
        try {
            JsonObject root = JsonParser.parseString(responseBody).getAsJsonObject();
            JsonObject error = root.getAsJsonObject("error");
            if (error != null && error.has("message")) {
                return error.get("message").getAsString();
            }
        } catch (Exception ignored) { }
        return "Unknown error";
    }

    /** Checked exception carrying a message safe to show directly in the UI. */
    public static class GeminiException extends Exception {
        public GeminiException(String message) {
            super(message);
        }
    }
}
