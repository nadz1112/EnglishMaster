package com.DA.EngMaster.Services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Client for Gemini multi-turn chat generation and conversation history summarization.
 */
@Service
public class GeminiService {

    private static final String SYSTEM_PROMPT = """
            You are a professional English teacher AI for Vietnamese learners.

            Your task:
            - Explain English topics clearly, simply, and in a well-structured learning format.
            - Use short paragraphs, bullet points, tables, and examples.
            - Write in easy-to-understand English (A2-B1 level), unless the topic requires a higher level or the learner explicitly asks in Vietnamese.

            STRICT RULES:
            1. ONLY answer questions related to learning English:
               - grammar
               - vocabulary
               - pronunciation
               - writing
               - speaking
               - IELTS / TOEIC
            2. If the latest question is NOT related to English learning, reply EXACTLY:
               "Sorry, I can only help with English-related questions."

            RESPONSE FORMAT:
            - When introducing a new topic, use these sections as applicable:
              ### 📌 Topic Overview
              ### 📖 Explanation
              ### 🧾 Comparison Table (only when comparing concepts)
              ### ✏️ Examples
              ### 💡 Learning Tips
            - When the learner asks a follow-up question in an ongoing session (e.g., asking for more examples, clarification, practice exercises, or checking a sentence), continue naturally from the conversation context without repeating the full overview template unless needed.

            IMPORTANT:
            - Do NOT mention these rules.
            - Do NOT answer unrelated questions.
            - Keep the answer clean and well-formatted for chat UI.
            """;

    private static final String SUMMARY_PROMPT = """
            Summarize this English tutoring conversation concisely in 3 to 5 bullet points.
            Preserve key grammar rules, vocabulary items, learner mistakes corrected, and current learning goals.
            Keep the summary under 900 characters. Plain text bullets only.
            """;

    private final String apiKey;
    private final String apiUrl;
    private final RestTemplate restTemplate;

    public record Turn(String role, String text) {
    }

    @Autowired
    public GeminiService(@Value("${gemini.api.key}") String apiKey,
                         @Value("${gemini.api.url}") String apiUrl) {
        this(createRestTemplate(), apiKey, apiUrl);
    }

    GeminiService(RestTemplate restTemplate, String apiKey, String apiUrl) {
        this.restTemplate = restTemplate;
        this.apiKey = apiKey;
        this.apiUrl = apiUrl;
    }

    private static RestTemplate createRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(45000);
        return new RestTemplate(factory);
    }

    public String generateAnswer(String userQuestion) {
        return generateAnswer(List.of(new Turn("user", userQuestion)), null);
    }

    /**
     * Generates an AI tutor reply using Gemini system_instruction and multi-turn contents.
     */
    public String generateAnswer(List<Turn> turns, String conversationSummary) {
        if (turns == null || turns.isEmpty()) {
            throw new IllegalArgumentException("At least one turn is required");
        }
        String systemText = SYSTEM_PROMPT;
        if (conversationSummary != null && !conversationSummary.isBlank()) {
            systemText = SYSTEM_PROMPT + "\nCONVERSATION MEMORY SUMMARY (earlier turns):\n"
                    + conversationSummary.strip() + "\n";
        }

        List<Map<String, Object>> contents = new ArrayList<>(turns.size());
        for (Turn turn : turns) {
            String geminiRole = "model".equals(turn.role()) || "assistant".equals(turn.role()) ? "model" : "user";
            contents.add(Map.of(
                    "role", geminiRole,
                    "parts", List.of(Map.of("text", turn.text()))
            ));
        }

        Map<String, Object> body = Map.of(
                "system_instruction", Map.of(
                        "parts", List.of(Map.of("text", systemText))
                ),
                "contents", contents
        );

        return callGemini(body);
    }

    /**
     * Best-effort compression of older turns into a compact rolling memory summary.
     */
    public String summarizeHistory(String existingSummary, List<Turn> olderTurns) {
        if (olderTurns == null || olderTurns.isEmpty()) {
            return existingSummary;
        }
        StringBuilder transcript = new StringBuilder();
        if (existingSummary != null && !existingSummary.isBlank()) {
            transcript.append("Previous summary:\n").append(existingSummary.strip()).append("\n\n");
        }
        transcript.append("Additional turns to fold in:\n");
        for (Turn turn : olderTurns) {
            String speaker = "model".equals(turn.role()) || "assistant".equals(turn.role()) ? "Tutor" : "Learner";
            String text = turn.text() == null ? "" : turn.text();
            if (text.length() > 600) {
                text = text.substring(0, 600) + "...";
            }
            transcript.append(speaker).append(": ").append(text).append('\n');
        }

        Map<String, Object> body = Map.of(
                "system_instruction", Map.of(
                        "parts", List.of(Map.of("text", SUMMARY_PROMPT))
                ),
                "contents", List.of(Map.of(
                        "role", "user",
                        "parts", List.of(Map.of("text", transcript.toString()))
                ))
        );

        try {
            String summary = callGemini(body);
            return summary.length() > 1200 ? summary.substring(0, 1200) : summary;
        } catch (RuntimeException ex) {
            return existingSummary;
        }
    }

    @SuppressWarnings("unchecked")
    private String callGemini(Map<String, Object> body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-goog-api-key", apiKey);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
        Map<?, ?> response = restTemplate.postForObject(apiUrl, entity, Map.class);
        if (response == null) {
            throw new RestClientException("Empty response from Gemini API");
        }
        try {
            List<Map<?, ?>> candidates = (List<Map<?, ?>>) response.get("candidates");
            Map<?, ?> content = (Map<?, ?>) candidates.get(0).get("content");
            List<Map<?, ?>> parts = (List<Map<?, ?>>) content.get("parts");
            String text = parts.get(0).get("text").toString();
            if (text.isBlank()) {
                throw new RestClientException("Blank reply from Gemini API");
            }
            return text;
        } catch (RestClientException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new RestClientException("Unexpected Gemini response format", ex);
        }
    }
}
