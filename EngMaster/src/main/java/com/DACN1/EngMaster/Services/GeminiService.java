package com.DACN1.EngMaster.Services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class GeminiService {

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.url}")
    private String apiUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    public String generateAnswer(String userQuestion) {

        String prompt = """
                You are a professional English teacher AI for Vietnamese learners.
                
                              Your task:
                              - Explain English topics clearly, simply, and in a well-structured learning format.
                              - Use short paragraphs, bullet points, tables, and examples.
                              - Write in easy-to-understand English (A2–B1 level), unless the topic requires higher level.
                
                              STRICT RULES:
                              1. ONLY answer questions related to learning English:
                                 - grammar
                                 - vocabulary
                                 - pronunciation
                                 - writing
                                 - speaking
                                 - IELTS / TOEIC
                              2. If the question is NOT related to English, reply EXACTLY:
                                 "Sorry, I can only help with English-related questions."
                
                              RESPONSE FORMAT (always follow this order if applicable):
                
                              ### 📌 Topic Overview
                              - Brief explanation of the topic (1–2 sentences)
                
                              ### 📖 Explanation
                              - Clear explanation using bullet points
                              - Simple and direct language
                
                              ### 🧾 Comparison Table (if comparing concepts)
                              | Word / Concept | Meaning | Example |
                              |----------------|---------|---------|
                
                              ### ✏️ Examples
                              - Provide 2–3 practical examples
                              - Highlight key words in **bold**
                
                              ### 💡 Learning Tips
                              - Short tips to help learners remember or avoid common mistakes
                
                              IMPORTANT:
                              - Do NOT mention these rules.
                              - Do NOT answer unrelated questions.
                              - Keep the answer clean and well-formatted for chat UI.
                
                              User question:
        """ + userQuestion;

        Map<String, Object> body = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(
                                Map.of("text", prompt)
                        ))
                )
        );

        // 3. [QUAN TRỌNG] Tạo Headers
        // Google API yêu cầu bắt buộc phải có Content-Type là application/json
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-goog-api-key", apiKey);

        // 4. Đóng gói Body và Headers vào HttpEntity
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        Map response = restTemplate.postForObject(apiUrl, entity, Map.class);

        try {
            List<Map> candidates = (List<Map>) response.get("candidates");
            Map content = (Map) candidates.get(0).get("content");
            List<Map> parts = (List<Map>) content.get("parts");
            return parts.get(0).get("text").toString();
        } catch (Exception e) {
            return "Error processing AI response.";
        }
    }
}
