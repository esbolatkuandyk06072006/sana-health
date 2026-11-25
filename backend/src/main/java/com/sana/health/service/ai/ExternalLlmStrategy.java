package com.sana.health.service.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sana.health.entity.UrgencyLevel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * External LLM Strategy (activates automatically when AI_API_KEY is configured).
 */
@Component
public class ExternalLlmStrategy implements AiTriageStrategy {

    private final String apiKey;
    private final String apiUrl;
    private final String model;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public ExternalLlmStrategy(
        @Value("${app.ai.api-key:}") String apiKey,
        @Value("${app.ai.api-url:https://api.openai.com/v1/chat/completions}") String apiUrl,
        @Value("${app.ai.model:gpt-4o-mini}") String model,
        ObjectMapper objectMapper
    ) {
        this.apiKey = apiKey;
        this.apiUrl = apiUrl;
        this.model = model;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    }

    @Override
    public boolean isAvailable() {
        return apiKey != null && !apiKey.isBlank();
    }

    @Override
    public int priority() {
        return 100;
    }

    @Override
    public AiTriageResult analyze(AiTriageContext context) {
        try {
            String systemPrompt = """
                You are Sana AI, a careful clinical triage assistant for Sana Smart Clinic.
                Respond in the same language as the user (Russian, Kazakh, or English).
                Consider the patient's EMR allergies and chronic conditions.
                Always include a brief medical disclaimer (not a substitute for a physician).
                Return STRICT JSON with keys:
                - "reply": helpful structured response with pre-visit recommendations and allergy precautions
                - "urgency": one of "LOW", "MEDIUM", "URGENT"
                - "specialty": one of "Therapist", "ENT", "Cardiologist", "Neurologist", "Dermatologist", "Gastroenterologist", "Ophthalmologist", "Pediatrician", "Endocrinologist"
                """;

            String userPrompt = String.format(
                "Patient: %s | Blood: %s | Chronic: %s | Allergies: %s\nSymptoms: %s",
                context.patientName(),
                context.bloodType(),
                context.chronicConditions() != null ? context.chronicConditions() : "none",
                context.allergies().isEmpty() ? "none" : String.join(", ", context.allergies()),
                context.userMessage()
            );

            Map<String, Object> payload = Map.of(
                "model", model,
                "response_format", Map.of("type", "json_object"),
                "temperature", 0.3,
                "messages", List.of(
                    Map.of("role", "system", "content", systemPrompt),
                    Map.of("role", "user", "content", userPrompt)
                )
            );

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(apiUrl))
                .timeout(Duration.ofSeconds(15))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                JsonNode root = objectMapper.readTree(response.body());
                String content = root.path("choices").path(0).path("message").path("content").asText();
                JsonNode parsed = objectMapper.readTree(content);
                String reply = parsed.path("reply").asText();
                UrgencyLevel urgency = parseUrgency(parsed.path("urgency").asText("MEDIUM"));
                String specialty = parsed.path("specialty").asText("Therapist");
                if (reply != null && !reply.isBlank()) {
                    return new AiTriageResult(reply, urgency, specialty, "ExternalLlmStrategy");
                }
            }
        } catch (Exception ignored) {
            // Fall through so SanaAiService can seamlessly use ClinicalTriageStrategy
        }
        return null;
    }

    private UrgencyLevel parseUrgency(String val) {
        try {
            return UrgencyLevel.valueOf(val.trim().toUpperCase());
        } catch (Exception e) {
            return UrgencyLevel.MEDIUM;
        }
    }
}
