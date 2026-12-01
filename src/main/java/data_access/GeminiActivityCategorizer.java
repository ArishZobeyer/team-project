package data_access;

import entity.ActivityCategory;
import org.json.JSONArray;
import org.json.JSONObject;
import use_case.categorize_activity.ActivityCategorizer;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.stream.Collectors;

/**
 * Calls the Gemini API to classify an activity name into one of our predefined categories.
 * Used by the categorize_activity use case via the ActivityCategorizer interface.
 */
public class GeminiActivityCategorizer implements ActivityCategorizer {

    private static final String MODEL = "gemini-3.8-flash";
    private static final String API_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/" + MODEL + ":generateContent";
    private static final String ENV_KEY_NAME = "GEMINI_API_KEY";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(15);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(25);

    private final HttpClient httpClient;
    private final String apiKey;

    /** Loads the API key from the local .env file when constructed in Main. */
    public GeminiActivityCategorizer() {
        this(loadApiKeyFromDotEnv());
    }

    /** Takes an explicit API key (useful for unit tests without a .env file). */
    public GeminiActivityCategorizer(String apiKey) {
        this.apiKey = apiKey;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .build();
    }

    @Override
    public String categorize(String activityName) {
        // Return "" when no key is set or the name is blank; the interactor passes this to
        // ActivityCategory.fromLabel(), which turns "" into UNCATEGORIZED.
        if (apiKey == null || apiKey.isBlank() || activityName == null || activityName.isBlank()) {
            return "";
        }

        try {
            String allowedCategories = ActivityCategory.defaults().stream()
                    .map(ActivityCategory::getName)
                    .collect(Collectors.joining(", "));

            String prompt = "Categorize the following daily activity into EXACTLY ONE of these categories: ["
                    + allowedCategories + "]. "
                    + "Reply with ONLY the exact category name and nothing else. "
                    + "Activity: \"" + activityName.trim() + "\"";

            // Gemini expects the prompt wrapped inside contents[0].parts[0].text.
            JSONObject textPart = new JSONObject().put("text", prompt);
            JSONObject contentObj = new JSONObject().put("parts", new JSONArray().put(textPart));
            JSONObject requestBody = new JSONObject().put("contents", new JSONArray().put(contentObj));

            // Send the key in a header instead of the URL so it doesn't show up in logs.
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(API_URL))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey)
                    .timeout(REQUEST_TIMEOUT)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody.toString()))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            // Non-200 means a bad key, rate limit, or server error; return "" so the app keeps working.
            if (response.statusCode() != 200) {
                System.err.println("Gemini API error: HTTP " + response.statusCode() + " - " + response.body());
                return "";
            }

            return extractTextFromResponse(response.body());

        } catch (Exception e) {
            // Network drops or timeouts shouldn't crash the app, so fall back to "" (UNCATEGORIZED).
            System.err.println("Failed to categorize '" + activityName + "': " + e.getMessage());
            return "";
        }
    }

    /** Pulls the text reply out of Gemini's nested JSON (candidates[0].content.parts[0].text). */
    private String extractTextFromResponse(String responseBody) {
        JSONObject root = new JSONObject(responseBody);

        // Use optJSONArray/optJSONObject so malformed responses return "" instead of throwing.
        JSONArray candidates = root.optJSONArray("candidates");
        if (candidates == null || candidates.isEmpty()) {
            return "";
        }
        JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
        if (content == null) {
            return "";
        }
        JSONArray parts = content.optJSONArray("parts");
        if (parts == null || parts.isEmpty()) {
            return "";
        }
        return parts.getJSONObject(0).optString("text", "").trim();
    }

    /** Reads GEMINI_API_KEY from .env in the project root; called by the default constructor. */
    private static String loadApiKeyFromDotEnv() {
        Path envPath = Paths.get(".env");

        // Teammates who haven't set up a .env file yet get "" so the app still runs offline.
        if (!Files.exists(envPath)) {
            return "";
        }

        try {
            for (String line : Files.readAllLines(envPath)) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                if (trimmed.startsWith(ENV_KEY_NAME + "=")) {
                    String value = trimmed.substring((ENV_KEY_NAME + "=").length()).trim();
                    // Strip surrounding quotes in case someone wrote GEMINI_API_KEY="abc...".
                    return value.replaceAll("^[\"']|[\"']$", "");
                }
            }
        } catch (IOException e) {
            // If .env can't be read, log a warning and return "" so startup isn't blocked.
            System.err.println("Warning: Could not read .env file: " + e.getMessage());
        }
        return "";
    }
}