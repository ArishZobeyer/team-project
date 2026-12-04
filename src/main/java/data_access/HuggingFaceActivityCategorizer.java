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
import java.util.List;
import java.util.stream.Collectors;

/**
 * Fallback categorizer using Hugging Face's Zero-Shot Classification API (facebook/bart-large-mnli).
 */
public class HuggingFaceActivityCategorizer implements ActivityCategorizer {

    private static final String MODEL = "facebook/bart-large-mnli";
    private static final String API_URL = "https://router.huggingface.co/hf-inference/models/" + MODEL;
    private static final String ENV_KEY_NAME = "HF_TOKEN";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(20);

    private final HttpClient httpClient;
    private final String apiToken;

    /** Loads the Hugging Face token from the local .env file when constructed in Main. */
    public HuggingFaceActivityCategorizer() {
        this(DotEnvLoader.get(ENV_KEY_NAME));
    }

    /** Takes an explicit token (useful for unit tests without a .env file). */
    public HuggingFaceActivityCategorizer(String apiToken) {
        this.apiToken = apiToken;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .build();
    }

    @Override
    public String categorize(String activityName) {
        if (apiToken == null || apiToken.isBlank() || activityName == null || activityName.isBlank()) {
            return "";
        }

        try {
            List<String> candidateLabels = ActivityCategory.defaults().stream()
                    .map(ActivityCategory::getName)
                    .collect(Collectors.toList());

            JSONObject parameters = new JSONObject()
                    .put("candidate_labels", new JSONArray(candidateLabels))
                    .put("hypothesis_template", "This daily activity is {}.")
                    .put("multi_label", false);

            JSONObject requestBody = new JSONObject()
                    .put("inputs", activityName.trim())
                    .put("parameters", parameters);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(API_URL))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiToken)
                    .timeout(REQUEST_TIMEOUT)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody.toString()))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                System.err.println("Hugging Face API error: HTTP " + response.statusCode() + " - " + response.body());
                return "";
            }

            return extractTopLabel(response.body());
        } catch (Exception e) {
            System.err.println("Failed to categorize '" + activityName + "' with Hugging Face: " + e.getMessage());
            return "";
        }
    }

    private String extractTopLabel(String responseBody) {
        String trimmed = responseBody.trim();
        if (trimmed.startsWith("[")) {
            JSONArray results = new JSONArray(trimmed);
            if (!results.isEmpty()) {
                return results.getJSONObject(0).optString("label", "").trim();
            }
        } else if (trimmed.startsWith("{")) {
            // Fallback parser in case a provider returns {"labels": [...], "scores": [...]}
            JSONObject obj = new JSONObject(trimmed);
            JSONArray labels = obj.optJSONArray("labels");
            if (labels != null && !labels.isEmpty()) {
                return labels.optString(0, "").trim();
            }
        }
        return "";
    }
}