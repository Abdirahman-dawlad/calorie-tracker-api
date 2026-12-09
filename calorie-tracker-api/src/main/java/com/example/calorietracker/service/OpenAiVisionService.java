package com.example.calorietracker.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Base64;
import java.util.List;
import java.util.Map;

@Service
public class OpenAiVisionService {

    private static final String PROMPT = """
            You are a nutrition assistant. Look at the meal photo and estimate its nutrition.
            Respond ONLY with a JSON object with exactly these keys:
            {"description": string (short, list the foods and rough portions),
             "calories": integer (kcal for the whole meal),
             "protein": number (grams),
             "carbs": number (grams),
             "fat": number (grams)}
            If the image does not contain food, return calories 0 and description "No food detected".
            """;

    private final RestClient client;
    private final ObjectMapper mapper;
    private final String apiKey;
    private final String model;

    public OpenAiVisionService(ObjectMapper mapper,
                               @Value("${openai.api-key:}") String apiKey,
                               @Value("${openai.model:gpt-4o-mini}") String model) {
        this.mapper = mapper;
        this.apiKey = apiKey;
        this.model = model;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10_000);
        factory.setReadTimeout(60_000);

        this.client = RestClient.builder()
                .baseUrl("https://api.openai.com/v1")
                .requestFactory(factory)
                .build();
    }

    public MealAnalysis analyze(byte[] imageBytes, String contentType) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("OPENAI_API_KEY is not set. Add it to your Run Configuration environment variables.");
        }

        String mime = (contentType == null || contentType.isBlank()) ? "image/jpeg" : contentType;
        String dataUrl = "data:" + mime + ";base64," + Base64.getEncoder().encodeToString(imageBytes);

        Map<String, Object> body = Map.of(
                "model", model,
                "response_format", Map.of("type", "json_object"),
                "max_tokens", 400,
                "messages", List.of(
                        Map.of("role", "user", "content", List.of(
                                Map.of("type", "text", "text", PROMPT),
                                Map.of("type", "image_url", "image_url", Map.of("url", dataUrl))
                        ))
                )
        );

        try {
            String response = client.post()
                    .uri("/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            String content = mapper.readTree(response)
                    .path("choices").path(0).path("message").path("content").asText();
            JsonNode json = mapper.readTree(content);

            return new MealAnalysis(
                    json.path("description").asText("Meal"),
                    json.path("calories").asInt(0),
                    json.path("protein").asDouble(0),
                    json.path("carbs").asDouble(0),
                    json.path("fat").asDouble(0)
            );
        } catch (Exception e) {
            throw new IllegalStateException("Could not analyze the photo: " + e.getMessage(), e);
        }
    }
}
