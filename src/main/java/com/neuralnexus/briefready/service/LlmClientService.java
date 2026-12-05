package com.neuralnexus.briefready.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.neuralnexus.briefready.config.LlmProperties;
import com.neuralnexus.briefready.dto.ChatRequest;
import com.neuralnexus.briefready.dto.RequirementItem;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Configurable LLM API client supporting Gemini and OpenAI-compatible providers.
 * API keys are read strictly server-side from environment variables / Spring configuration.
 */
@Service
public class LlmClientService {

    private final LlmProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public LlmClientService(LlmProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public boolean isEnabled() {
        return properties.isConfigured();
    }

    public String getProviderName() {
        if (!isEnabled()) {
            return "rule-engine";
        }
        return properties.getProvider().trim().toLowerCase();
    }

    public String getModelName() {
        return isEnabled() ? properties.getModel() : null;
    }

    public List<RequirementItem> analyzeRequest(String originalText, String language) throws Exception {
        String targetLang = "ta".equalsIgnoreCase(language) ? "Tamil (ta)" : "English (en)";
        String systemPrompt = """
                You are BriefReady, a strict evidence-gated project-scoping analyzer.
                Analyze the user's pasted project request and return ONLY valid JSON with this exact schema:
                {
                  "items": [
                    {
                      "category": "Deliverable" | "Feature" | "Technology" | "Constraint" | "Timeline" | "Responsibility" | "Objective" | "Decision",
                      "label": "Confirmed" | "Unclear" | "Missing",
                      "point": "Concise requirement or gap statement",
                      "quote": "EXACT verbatim substring copied character-for-character from the original request (required for Confirmed and Unclear; empty string for Missing)",
                      "reason": "Why it is Confirmed, Unclear, or Missing",
                      "clarificationNeeded": "What needs clarification (empty string if Confirmed)",
                      "question": "Short polite client question (empty string if Confirmed)",
                      "priority": "High" | "Medium" | "Low",
                      "impactArea": "Scope" | "Cost" | "Timeline" | "Delivery",
                      "missingKey": "optional key from: target_audience, project_objective, page_count, core_features, content_owner, deadline, hosting, budget, revisions, acceptance_criteria, definition_of_done"
                    }
                  ]
                }
                CRITICAL RULES:
                1. NEVER invent or assume requirements.
                2. Every Confirmed or Unclear item MUST include an EXACT verbatim substring in "quote" from the request.
                3. Flag vague terms like "modern", "simple", "user-friendly", "fast", "quickly", "professional", "ASAP" as Unclear with their exact quote.
                4. Flag missing decisions (target audience, project objective, page count, core features, content owner, deadline, hosting, budget, revision limits, acceptance criteria, definition of done) ONLY when NOT explicitly stated in the request.
                5. Write point, reason, clarificationNeeded, and question in %s, while ALWAYS keeping "quote" as the EXACT verbatim substring from the original request.
                """.formatted(targetLang);

        String userPrompt = "Original request:\n\"\"\"\n" + originalText + "\n\"\"\"";
        String raw = invokeProvider(systemPrompt, userPrompt, true);
        String cleaned = stripCodeFences(raw);

        JsonNode root = objectMapper.readTree(cleaned);
        JsonNode itemsNode = root.isArray() ? root : root.get("items");
        if (itemsNode == null || !itemsNode.isArray()) {
            throw new IllegalStateException("LLM JSON response did not contain an 'items' array.");
        }
        return objectMapper.convertValue(itemsNode, new TypeReference<>() {});
    }

    public String chatGrounded(String message, String targetLanguage, ChatRequest.ChatContext context) throws Exception {
        String langInstruction = switch (targetLanguage == null ? "en" : targetLanguage.toLowerCase()) {
            case "ta" -> "Tamil (in Tamil script)";
            case "tanglish" -> "Tanglish (natural conversational Tamil written using English/Roman letters, e.g., 'Indha request-la ... confirm pannunga')";
            default -> "English";
        };
        String systemPrompt = """
                You are BriefReady's grounded project-scoping assistant.
                RULES:
                1. Answer ONLY using the provided original request, analyzed items, draft brief, and client questions.
                2. NEVER invent new requirements or introduce unsupported assumptions.
                3. Preserve any quoted phrases from the original request verbatim in quotes.
                4. Respond concisely and politely in %s.
                """.formatted(langInstruction);

        String contextJson = objectMapper.writeValueAsString(context != null ? context : Map.of());
        String userPrompt = "Grounded Brief Context (JSON):\n" + contextJson + "\n\nUser Question: " + message;
        return invokeProvider(systemPrompt, userPrompt, false).trim();
    }

    private String invokeProvider(String systemPrompt, String userPrompt, boolean jsonMode) throws Exception {
        String provider = getProviderName();
        if ("openai".equals(provider) || "openai-compatible".equals(provider)) {
            return callOpenAiCompatible(systemPrompt, userPrompt, jsonMode);
        }
        return callGemini(systemPrompt, userPrompt, jsonMode);
    }

    private String callGemini(String systemPrompt, String userPrompt, boolean jsonMode) throws Exception {
        String base = (properties.getBaseUrl() != null && !properties.getBaseUrl().isBlank())
                ? properties.getBaseUrl().replaceAll("/+$", "")
                : "https://generativelanguage.googleapis.com/v1beta";

        String encodedModel = URLEncoder.encode(properties.getModel(), StandardCharsets.UTF_8);
        String encodedKey = URLEncoder.encode(properties.getApiKey(), StandardCharsets.UTF_8);
        String url = base + "/models/" + encodedModel + ":generateContent?key=" + encodedKey;

        Map<String, Object> responseSchema = Map.of(
                "type", "OBJECT",
                "properties", Map.of(
                        "items", Map.of(
                                "type", "ARRAY",
                                "items", Map.of(
                                        "type", "OBJECT",
                                        "properties", Map.ofEntries(
                                                Map.entry("category", Map.of("type", "STRING")),
                                                Map.entry("label", Map.of("type", "STRING")),
                                                Map.entry("point", Map.of("type", "STRING")),
                                                Map.entry("quote", Map.of("type", "STRING")),
                                                Map.entry("reason", Map.of("type", "STRING")),
                                                Map.entry("clarificationNeeded", Map.of("type", "STRING")),
                                                Map.entry("question", Map.of("type", "STRING")),
                                                Map.entry("priority", Map.of("type", "STRING")),
                                                Map.entry("impactArea", Map.of("type", "STRING")),
                                                Map.entry("missingKey", Map.of("type", "STRING"))
                                        ),
                                        "required", List.of("category", "label", "point", "quote", "reason", "priority")
                                )
                        )
                ),
                "required", List.of("items")
        );

        Map<String, Object> generationConfig = jsonMode
                ? Map.of("temperature", 0.1, "responseMimeType", "application/json", "responseSchema", responseSchema)
                : Map.of("temperature", 0.25);

        Map<String, Object> payload = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", systemPrompt))),
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", userPrompt)))),
                "generationConfig", generationConfig
        );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(Math.max(5, properties.getTimeoutSeconds())))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 503 || response.statusCode() == 429) {
            Thread.sleep(450);
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            String detail = extractErrorDetail(response.body());
            throw new IllegalStateException("Gemini API returned HTTP " + response.statusCode() + detail);
        }

        JsonNode root = objectMapper.readTree(response.body());
        JsonNode parts = root.path("candidates").path(0).path("content").path("parts");
        StringBuilder sb = new StringBuilder();
        if (parts.isArray()) {
            for (JsonNode part : parts) {
                sb.append(part.path("text").asText(""));
            }
        }
        String text = sb.toString().trim();
        if (text.isEmpty()) {
            throw new IllegalStateException("Gemini API returned an empty response.");
        }
        return text;
    }

    private String callOpenAiCompatible(String systemPrompt, String userPrompt, boolean jsonMode) throws Exception {
        String url = (properties.getBaseUrl() != null && !properties.getBaseUrl().isBlank())
                ? properties.getBaseUrl().replaceAll("/+$", "")
                : "https://api.openai.com/v1/chat/completions";
        if (!url.endsWith("/chat/completions")) {
            url = url + "/chat/completions";
        }

        Map<String, Object> payload = jsonMode
                ? Map.of(
                        "model", properties.getModel(),
                        "temperature", 0.15,
                        "response_format", Map.of("type", "json_object"),
                        "messages", List.of(
                                Map.of("role", "system", "content", systemPrompt),
                                Map.of("role", "user", "content", userPrompt)
                        )
                )
                : Map.of(
                        "model", properties.getModel(),
                        "temperature", 0.25,
                        "messages", List.of(
                                Map.of("role", "system", "content", systemPrompt),
                                Map.of("role", "user", "content", userPrompt)
                        )
                );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(Math.max(5, properties.getTimeoutSeconds())))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + properties.getApiKey())
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            String detail = extractErrorDetail(response.body());
            throw new IllegalStateException("LLM API returned HTTP " + response.statusCode() + detail);
        }

        JsonNode root = objectMapper.readTree(response.body());
        String text = root.path("choices").path(0).path("message").path("content").asText("").trim();
        if (text.isEmpty()) {
            throw new IllegalStateException("LLM API returned an empty completion.");
        }
        return text;
    }

    private String extractErrorDetail(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            return "";
        }
        try {
            JsonNode errRoot = objectMapper.readTree(responseBody);
            String msg = errRoot.path("error").path("message").asText("").trim();
            if (!msg.isEmpty()) {
                msg = msg.replaceAll("key=[^&\\s]+", "key=***");
                return ": " + msg;
            }
        } catch (Exception ignored) {
            // Ignore non-JSON error body
        }
        return "";
    }

    static String stripCodeFences(String raw) {
        if (raw == null) return "";
        String s = raw.trim();
        if (s.startsWith("```json")) {
            s = s.substring(7);
        } else if (s.startsWith("```")) {
            s = s.substring(3);
        }
        if (s.endsWith("```")) {
            s = s.substring(0, s.length() - 3);
        }
        return s.trim();
    }
}
