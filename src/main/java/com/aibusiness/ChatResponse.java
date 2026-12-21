package com.aibusiness;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ChatResponse(
        String model,
        ChatMessage message,
        boolean done
) {}