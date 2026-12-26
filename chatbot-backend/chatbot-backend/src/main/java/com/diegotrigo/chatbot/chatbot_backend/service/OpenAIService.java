package com.diegotrigo.chatbot.chatbot_backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;

@Service
public class OpenAIService {

    /** Tope de tokens por respuesta: acota el coste de cada mensaje. */
    private static final int MAX_COMPLETION_TOKENS = 1000;

    private final RestClient restClient;
    private final String apiKey;
    private final String model;

    public OpenAIService(RestClient.Builder builder,
                         @Value("${openai.api.key}") String apiKey,
                         @Value("${openai.model}") String model) {
        this.restClient = builder.baseUrl("https://api.openai.com/v1").build();
        this.apiKey = apiKey;
        this.model = model;
    }

    /** Envía el mensaje a OpenAI y devuelve solo el texto de la respuesta. */
    public String getChatCompletion(String prompt) {
        if (apiKey.isBlank()) {
            throw new IllegalStateException("Falta configurar OPENAI_API_KEY");
        }

        ChatResponse response = restClient.post()
                .uri("/chat/completions")
                .headers(headers -> headers.setBearerAuth(apiKey))
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ChatRequest(model, List.of(new Message("user", prompt)), MAX_COMPLETION_TOKENS, "none"))
                .retrieve()
                .body(ChatResponse.class);

        if (response == null || response.choices() == null || response.choices().isEmpty()
                || response.choices().get(0).message() == null
                || response.choices().get(0).message().content() == null) {
            throw new IllegalStateException("OpenAI ha devuelto una respuesta sin texto");
        }
        return response.choices().get(0).message().content();
    }

    // Los nombres de los componentes son los de la API de OpenAI.
    record ChatRequest(String model, List<Message> messages, int max_completion_tokens, String reasoning_effort) {}

    record Message(String role, String content) {}

    record ChatResponse(List<Choice> choices) {}

    record Choice(Message message) {}
}
