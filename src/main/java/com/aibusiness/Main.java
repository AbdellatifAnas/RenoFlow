package com.aibusiness;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;

public class Main {

    public static void main(String[] args) throws Exception {

        OllamaChatClient client = new OllamaChatClient();
        LeadExtractor extractor = new LeadExtractor();
        LeadService leadService = new LeadService();

        Scanner scanner = new Scanner(System.in);

        List<ChatMessage> history = new ArrayList<>();

        history.add(new ChatMessage(
                "system",
                """
                You are a home renovation assistant.

                Collect the customer's name, budget
                and renovation requirements.

                Ask relevant questions.
                Keep your answers concise.
                Do not invent prices or company policies.
                """
        ));

        System.out.println("=== AI Renovation Agent ===");
        System.out.println("Type /save to save a lead.");
        System.out.println("Type exit to quit.");

        while (true) {

            System.out.print("\nYou: ");
            String input = scanner.nextLine();

            if (input.equalsIgnoreCase("exit")) {
                break;
            }

            if (input.isBlank()) {
                continue;
            }

            // Handle the save command
            if (input.equalsIgnoreCase("/save")) {

                LeadDraft draft;

                try {
                    draft = extractor.extract(history);
                } catch (java.io.IOException e) {
                    System.out.println(
                            "Extraction failed. Nothing saved."
                    );
                    continue;
                }

                // Validate required information
                if (draft == null
                        || isMissing(draft.name())
                        || isMissing(draft.budget())
                        || isMissing(draft.project())) {

                    System.out.println(
                            "Missing customer information."
                    );

                    continue;
                }

                // Preview extracted data
                System.out.println("\nLead preview:");
                System.out.println("Name: " + draft.name());
                System.out.println("Budget: " + draft.budget());
                System.out.println("Project: " + draft.project());

                System.out.print("Save this lead? (yes/no): ");

                String confirmation = scanner.nextLine();

                if (confirmation.equalsIgnoreCase("yes")) {

                    Lead lead = new Lead(
                            UUID.randomUUID().toString(),
                            draft.name(),
                            draft.budget(),
                            draft.project(),
                            Instant.now().toString()
                    );

                    System.out.println(
                            "Saved at: "
                                    + leadService.saveLead(lead)
                    );

                } else {
                    System.out.println("Save cancelled.");
                }

                continue;
            }

            // Normal conversation
            history.add(new ChatMessage("user", input));

            ChatRequest request = new ChatRequest(
                    "qwen2.5:3b",
                    history,
                    false
            );

            ChatResponse response = client.chat(request);

            String answer = response.message().content();

            history.add(new ChatMessage("assistant", answer));

            System.out.println("\nAI: " + answer);
        }

        scanner.close();
    }

    private static boolean isMissing(String value) {
        return value == null
                || value.isBlank()
                || value.equalsIgnoreCase("unknown")
                || value.equalsIgnoreCase("null");
    }
}