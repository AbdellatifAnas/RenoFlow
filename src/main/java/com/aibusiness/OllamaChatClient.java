package com.aibusiness;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class OllamaChatClient {

    private final HttpClient httpClient =
            HttpClient.newHttpClient();

    private final ObjectMapper objectMapper =
            new ObjectMapper();

    private static final String API_URL =
            "http://localhost:11434/api/chat";

    public ChatResponse chat(ChatRequest request)
            throws IOException, InterruptedException {

        String json =
                objectMapper.writeValueAsString(request);

        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(API_URL))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofMinutes(5))
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> httpResponse = httpClient.send(
                httpRequest,
                HttpResponse.BodyHandlers.ofString()
        );

        if (httpResponse.statusCode() != 200) {
            throw new IOException(
                    "Ollama error: " + httpResponse.statusCode()
                            + " - " + httpResponse.body()
            );
        }

        return objectMapper.readValue(
                httpResponse.body(),
                ChatResponse.class
        );
    }
}