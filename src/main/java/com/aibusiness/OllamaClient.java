package com.aibusiness;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class OllamaClient {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    private static final String API_URL =
            "http://localhost:11434/api/generate";

    public OllamaClient() {
        this.httpClient = HttpClient.newHttpClient();
        this.objectMapper = new ObjectMapper();
    }

    public OllamaResponse generate(OllamaRequest request)
            throws IOException, InterruptedException {

        // Convert Java object to JSON
        String json = objectMapper.writeValueAsString(request);

        // Build HTTP request
        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(API_URL))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofMinutes(5))
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        // Send HTTP request
        HttpResponse<String> httpResponse = httpClient.send(
                httpRequest,
                HttpResponse.BodyHandlers.ofString()
        );

        // Validate HTTP status code
        if (httpResponse.statusCode() != 200) {
            throw new IOException(
                    "Ollama API error: "
                            + httpResponse.statusCode()
                            + " - "
                            + httpResponse.body()
            );
        }

        // Convert JSON response to Java object
        return objectMapper.readValue(
                httpResponse.body(),
                OllamaResponse.class
        );
    }
}