package com.aibusiness;

public record ChatMessage(
        String role,
        String content
) {}