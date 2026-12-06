import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

public class FirstCall {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    // Models are tried in this order. Edit the names if Google's docs list newer ones.
    private static final List<String> MODELS =
            List.of("gemini-3.5-flash", "gemini-2.5-flash", "gemini-2.5-flash-lite");
    private static final int ATTEMPTS_PER_MODEL = 2;

    public static void main(String[] args) throws Exception {
        System.out.println(askGemini(
                "Explain what a StaleElementReferenceException is in Selenium, in two sentences."));
    }

    static String askGemini(String prompt) throws Exception {
        String apiKey = System.getenv("GEMINI_API_KEY");
        String requestJson = buildRequestJson(prompt);
        String lastProblem = "no attempt was made";

        for (String model : MODELS) {
            HttpRequest request = buildRequest(model, apiKey, requestJson);

            for (int attempt = 1; attempt <= ATTEMPTS_PER_MODEL; attempt++) {
                try {
                    HttpResponse<String> response =
                            CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                    int status = response.statusCode();

                    if (status == 200) {
                        return extractText(response.body());
                    }
                    lastProblem = model + " returned " + status + ": " + response.body();

                    if (status == 404) {
                        System.out.println(model + " was not found, skipping it.");
                        break;
                    }
                    if (!isRetryable(status)) {
                        // e.g. 400 or 403: a problem with the request or key, so retrying won't help
                        throw new RuntimeException("API error " + lastProblem);
                    }
                    System.out.println(model + " is busy (status " + status + "), attempt "
                            + attempt + " of " + ATTEMPTS_PER_MODEL);
                } catch (IOException e) {
                    lastProblem = model + " network problem: " + e.getMessage();
                    System.out.println(model + " network problem (" + e.getMessage()
                            + "), attempt " + attempt + " of " + ATTEMPTS_PER_MODEL);
                }
                if (attempt < ATTEMPTS_PER_MODEL) {
                    Thread.sleep(5000L * attempt);
                }
            }
            System.out.println("Giving up on " + model + " for now.");
        }
        throw new RuntimeException("All models failed. Last problem: " + lastProblem);
    }

    private static String buildRequestJson(String prompt) throws IOException {
        // Jackson builds the JSON, so quotes and line breaks in the prompt are handled safely
        ObjectNode part = MAPPER.createObjectNode().put("text", prompt);
        ObjectNode content = MAPPER.createObjectNode();
        content.putArray("parts").add(part);
        ObjectNode body = MAPPER.createObjectNode();
        body.putArray("contents").add(content);
        return MAPPER.writeValueAsString(body);
    }

    private static HttpRequest buildRequest(String model, String apiKey, String json) {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                + model + ":generateContent";
        return HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(90))
                .header("x-goog-api-key", apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
    }

    private static String extractText(String responseBody) throws IOException {
        JsonNode root = MAPPER.readTree(responseBody);
        StringBuilder answer = new StringBuilder();
        for (JsonNode p : root.path("candidates").path(0).path("content").path("parts")) {
            answer.append(p.path("text").asText());
        }
        return answer.toString();
    }

    private static boolean isRetryable(int status) {
        return status == 429 || status == 500 || status == 503 || status == 504;
    }
}