package com.aibusiness;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {

        this.chatService = chatService;
    }

    @PostMapping("/chat")
    public AgentReply chat(
            @RequestBody UserMessage request
    ) {

        if (request.message() == null
                || request.message().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Message cannot be empty."
            );
        }

        if (request.message().length() > 2000) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Message is too long."
            );
        }

        try {

            String reply = chatService.generateReply(
                    request.message()
            );

            return new AgentReply(reply);

        } catch (IOException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to communicate with Ollama."
            );

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Request interrupted."
            );
        }
    }

    @PostMapping("/leads/preview")
    public ChatService.Preview preview() {

        try {

            return chatService.preview();

        } catch (IllegalStateException e) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Start a conversation first."
            );
        }
    }

    @PostMapping(
            value = "/leads/confirm",
            consumes = "application/json"
    )
    public Map<String, String> confirm(
            @RequestBody ChatService.Confirmation request
    ) {

        try {

            String projectId =
                    chatService.confirm(request);

            return Map.of(
                    "id",
                    projectId
            );

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please check your inquiry details."
            );

        } catch (IllegalStateException e) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Please review your inquiry again."
            );

        } catch (DataAccessException | TransactionException e) {

            System.err.println(
                    "Database inquiry save failed: "
                            + e.getClass().getSimpleName()
            );

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to save your inquiry right now."
            );
        }
    }
}