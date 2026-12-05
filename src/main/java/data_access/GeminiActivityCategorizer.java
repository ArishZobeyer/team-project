package data_access;

import entity.ActivityCategory;
import org.json.JSONArray;
import org.json.JSONObject;
import use_case.categorize_activity.ActivityCategorizer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.stream.Collectors;

/**
 * Calls the Gemini API to classify an activity name into one of our predefined categories.
 */
public class GeminiActivityCategorizer implements ActivityCategorizer {

    public static final String DEFAULT_MODEL = "gemini-3.8-flash";
    public static final String LITE_MODEL = "gemini-3.5-flash-lite";

    private static final String BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final String ENV_KEY_NAME = "GEMINI_API_KEY";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

    private final HttpClient httpClient;
    private final String apiKey;
    private final String model;

    /** Loads the API key from the local .env file and uses the default Gemini model. */
    public GeminiActivityCategorizer() {
        this(DotEnvLoader.get(ENV_KEY_NAME), DEFAULT_MODEL);
    }

    /** Loads the API key from the local .env file for a specific Gemini model. */
    public GeminiActivityCategorizer(String model) {
        this(DotEnvLoader.get(ENV_KEY_NAME), model);
    }

    /** Takes an explicit API key and model (useful for unit tests without a .env file). */
    public GeminiActivityCategorizer(String apiKey, String model) {
        this.apiKey = apiKey;
        this.model = model;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .build();
    }

    @Override
    public String categorize(String activityName) {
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

            JSONObject textPart = new JSONObject().put("text", prompt);
            JSONObject contentObj = new JSONObject().put("parts", new JSONArray().put(textPart));
            JSONObject requestBody = new JSONObject().put("contents", new JSONArray().put(contentObj));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(BASE_URL + model + ":generateContent"))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey)
                    .timeout(REQUEST_TIMEOUT)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody.toString()))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                System.err.println("Gemini (" + model + ") error: HTTP "
                        + response.statusCode() + " - " + response.body());
                return "";
            }

            return extractTextFromResponse(response.body());
        } catch (Exception e) {
            System.err.println("Failed to categorize '" + activityName + "' with " + model + ": " + e.getMessage());
            return "";
        }
    }

    private String extractTextFromResponse(String responseBody) {
        JSONObject root = new JSONObject(responseBody);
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
}