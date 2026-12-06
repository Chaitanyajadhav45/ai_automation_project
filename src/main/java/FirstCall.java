import java.time.Duration;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class FirstCall {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    public static void main(String[] args) throws Exception {
        String answer = askGemini(
                "Explain what a StaleElementReferenceException is in Selenium, in two sentences.");
        System.out.println(answer);
    }

    static String askGemini(String prompt) throws Exception {
        String apiKey = System.getenv("GEMINI_API_KEY");
        String model = "gemini-3.5-flash";
        String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                + model + ":generateContent";

        // Jackson builds the JSON, so quotes and line breaks in the prompt are handled safely
        ObjectNode part = MAPPER.createObjectNode().put("text", prompt);
        ObjectNode content = MAPPER.createObjectNode();
        content.putArray("parts").add(part);
        ObjectNode body = MAPPER.createObjectNode();
        body.putArray("contents").add(content);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(90))
                .header("x-goog-api-key", apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(MAPPER.writeValueAsString(body)))
                .build();

        HttpResponse<String> response = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build()
                .send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new RuntimeException("API error " + response.statusCode() + ": " + response.body());
        }

        // Pull out only the answer text from the JSON
        JsonNode root = MAPPER.readTree(response.body());
        StringBuilder answer = new StringBuilder();
        for (JsonNode p : root.path("candidates").path(0).path("content").path("parts")) {
            answer.append(p.path("text").asText());
        }
        return answer.toString();
    }
}