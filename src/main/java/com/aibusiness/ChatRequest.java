package com.aibusiness;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ChatRequest(
        String model,
        List<ChatMessage> messages,
        boolean stream,
        String format
) {

    public ChatRequest(
            String model,
            List<ChatMessage> messages,
            boolean stream
    ) {
        this(model, messages, stream, null);
    }
}