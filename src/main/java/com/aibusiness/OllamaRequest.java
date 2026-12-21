package com.aibusiness;

public record OllamaRequest(
        String model,
        String system,
        String prompt,
        boolean stream
) {}