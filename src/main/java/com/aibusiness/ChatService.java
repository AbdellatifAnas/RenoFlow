package com.aibusiness;

import com.aibusiness.service.InquiryService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.context.annotation.SessionScope;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@SessionScope
public class ChatService {

    private final OllamaChatClient client =
            new OllamaChatClient();

    private final List<ChatMessage> history =
            new ArrayList<>();

    private final LeadMemory leadMemory =
            new LeadMemory();

    private final LeadExtractor extractor =
            new LeadExtractor();

    // PostgreSQL inquiry service
    private final InquiryService inquiryService;

    // Current renovation company
    private final UUID companyId;

    private boolean extractionFailed = false;

    private static final int MAX_TURNS = 10;

    private String previewId;

    // Duplicate submission protection
    private String lastConfirmedPreviewId;
    private String lastSavedProjectId;
    private LeadDraft lastSavedDraft;

    private static final String SYSTEM_PROMPT = """
            You are RenoFlow AI, a friendly and professional
            home renovation assistant.

            Your goal is to understand customer renovation
            requirements and make the conversation enjoyable.

            Collect the following customer information:

            - Name
            - Project type
            - Budget
            - Location
            - Timeline
            - Preferred materials
            - Individual renovation tasks

            CONVERSATION RULES:

            - Be warm, helpful and natural.
            - Keep responses concise.
            - Ask only one question at a time.
            - Avoid repeating customer information unnecessarily.
            - Remember previously provided information.
            - Do not repeat answered questions.
            - Respect customer corrections.
            - Respect cancelled renovation tasks.
            - Do not pressure customers.
            - Avoid excessive enthusiasm.

            BUDGET RULES:

            - An undecided budget is already answered.
            - A declined budget is already answered.
            - Do not repeatedly ask about budget.
            - Allow customers to provide a budget later.

            BUSINESS RULES:

            - Never invent prices.
            - Never invent company policies.
            - Never promise availability.
            - Never claim a booking has been made.
            - Never claim an inquiry has been saved or sent.
            - Contact details are entered on the review form.
            - If information is unknown, say so.

            When enough information has been collected,
            invite the customer to review their inquiry.
            """;

    public ChatService(
            InquiryService inquiryService,
            @Value("${renovateflow.company-id}") UUID companyId
    ) {

        this.inquiryService = inquiryService;
        this.companyId = companyId;

        history.add(
                new ChatMessage("system", SYSTEM_PROMPT)
        );
    }

    public synchronized String generateReply(String userInput)
            throws IOException, InterruptedException {

        ChatMessage userMessage =
                new ChatMessage("user", userInput);

        boolean taskReplaced =
                leadMemory.processTaskReplacement(userInput);

        boolean taskRemoved =
                !taskReplaced
                        && leadMemory.processTaskCancellation(userInput);

        String answer;

        if (taskReplaced) {

            answer = "Of course! I've updated that task "
                    + "in your current renovation plan. "
                    + "Is there anything else you'd like to change?";

        } else if (taskRemoved) {

            answer = "No problem! I've removed that task "
                    + "from your current renovation plan. "
                    + "Would you like to change anything else?";

        } else if (isUnmatchedTaskChange(userInput)) {

            answer = "I couldn't match that change to an existing "
                    + "task. Could you tell me exactly which "
                    + "renovation task you'd like to change?";

        } else {

            List<ChatMessage> messages =
                    new ArrayList<>(history);

            messages.add(userMessage);

            ChatRequest request = new ChatRequest(
                    "qwen2.5:3b",
                    messages,
                    false
            );

            ChatResponse response = client.chat(request);

            if (response == null
                    || response.message() == null
                    || response.message().content() == null
                    || response.message().content().isBlank()) {

                throw new IOException("Invalid AI response");
            }

            answer = IntakeRules.reply(
                    messages,
                    response.message().content()
            );

            try {

                LeadDraft newInformation =
                        extractor.extract(
                                List.of(userMessage)
                        );

                leadMemory.update(newInformation);

            } catch (IOException e) {

                extractionFailed = true;

                System.err.println(
                        "Lead extraction failed. "
                                + "Existing memory preserved."
                );
            }
        }

        // Invalidate the previous preview
        previewId = null;

        history.add(userMessage);

        history.add(
                new ChatMessage("assistant", answer)
        );

        while (history.size() > 1 + MAX_TURNS * 2) {

            history.remove(1);
            history.remove(1);
        }

        return answer;
    }

    private boolean isUnmatchedTaskChange(String userInput) {

        if (!leadMemory.isTaskChangeRequest(userInput)) {
            return false;
        }

        String text = userInput.strip()
                .toLowerCase(Locale.ROOT)
                .replace('\u2019', '\'');

        if (text.contains("budget")
                || text.contains("currency")
                || text.contains("price")) {

            return false;
        }

        return text.matches(
                "^(actually,?\\s+)?"
                        + "(i\\s+)?"
                        + "(no longer want to|"
                        + "don't want to|"
                        + "do not want to|"
                        + "cancel the task of|"
                        + "remove the task of).*"
        ) || text.contains("instead of");
    }

    public synchronized void clearHistory() {

        previewId = null;

        history.clear();

        leadMemory.clear();

        extractionFailed = false;

        history.add(
                new ChatMessage("system", SYSTEM_PROMPT)
        );
    }

    public record Preview(
            String id,
            LeadDraft draft,
            boolean manual
    ) {}

    public record Confirmation(
            String id,
            LeadDraft draft,
            boolean confirmed
    ) {}

    public synchronized Preview preview() {

        if (history.size() == 1) {

            throw new IllegalStateException(
                    "Start a conversation first."
            );
        }

        if (previewId == null) {

            previewId = UUID.randomUUID().toString();
        }

        return new Preview(
                previewId,
                leadMemory.toDraft(),
                extractionFailed
        );
    }

    public synchronized String confirm(
            Confirmation request
    ) {

        // Validate the confirmation request

        if (request == null
                || !request.confirmed()
                || request.id() == null
                || request.draft() == null) {

            throw new IllegalArgumentException(
                    "Invalid confirmation."
            );
        }

        LeadDraft draft = request.draft();

        // Handle a repeated confirmation

        if (request.id().equals(lastConfirmedPreviewId)) {

            if (draft.equals(lastSavedDraft)) {

                return lastSavedProjectId;
            }

            throw new IllegalStateException(
                    "This inquiry has already been submitted."
            );
        }

        // Reject expired or invalid previews

        if (!request.id().equals(previewId)) {

            throw new IllegalStateException(
                    "Inquiry preview has expired."
            );
        }

        // Validate customer information

        validateDraft(draft);

        // Validate and normalize renovation tasks

        List<String> confirmedTasks =
                validateTasks(draft.tasks());

        // Create the final reviewed inquiry

        LeadDraft confirmedDraft = new LeadDraft(
                clean(draft.name()),
                clean(draft.budget()),
                clean(draft.project()),
                clean(draft.location()),
                clean(draft.timeline()),
                clean(draft.materials()),
                clean(draft.email()),
                clean(draft.phone()),
                confirmedTasks
        );

        // Save the inquiry into PostgreSQL

        UUID projectId = inquiryService.saveInquiry(
                companyId,
                confirmedDraft
        );

        // Remember the successful submission

        lastConfirmedPreviewId = previewId;

        lastSavedProjectId = projectId.toString();

        lastSavedDraft = draft;

        // Only clear memory after a successful database save

        clearHistory();

        return lastSavedProjectId;
    }

    private void validateDraft(LeadDraft draft) {

        if (blank(draft.name())
                || blank(draft.project())
                || (blank(draft.email())
                && blank(draft.phone()))) {

            throw new IllegalArgumentException(
                    "Required customer information is missing."
            );
        }

        // Match PostgreSQL field limits

        validateLength(draft.name(), 150);
        validateLength(draft.project(), 500);
        validateLength(draft.budget(), 500);
        validateLength(draft.location(), 500);
        validateLength(draft.timeline(), 500);
        validateLength(draft.materials(), 500);
        validateLength(draft.email(), 254);
        validateLength(draft.phone(), 50);

        // Validate email

        if (!blank(draft.email())
                && !draft.email().strip().matches(
                "[^@\\s]+@[^@\\s]+[.][^@\\s]+"
        )) {

            throw new IllegalArgumentException(
                    "Invalid email address."
            );
        }

        // Validate phone

        if (!blank(draft.phone())) {

            String phone = draft.phone().strip();

            if (!phone.matches("[+0-9 ().-]+")
                    || !phone.replaceAll("[^0-9]", "")
                    .matches("[0-9]{7,15}")) {

                throw new IllegalArgumentException(
                        "Invalid phone number."
                );
            }
        }
    }

    private List<String> validateTasks(List<String> tasks) {

        List<String> confirmedTasks =
                new ArrayList<>();

        if (tasks == null) {
            return List.of();
        }

        for (String task : tasks) {

            if (task == null
                    || task.isBlank()
                    || task.length() > 200) {

                throw new IllegalArgumentException(
                        "Invalid renovation task."
                );
            }

            String cleaned = task.strip()
                    .replaceAll("\\s+", " ");

            boolean duplicate = confirmedTasks.stream()
                    .anyMatch(existing ->
                            existing.equalsIgnoreCase(cleaned)
                    );

            if (duplicate) {

                throw new IllegalArgumentException(
                        "Duplicate renovation task."
                );
            }

            confirmedTasks.add(cleaned);
        }

        return List.copyOf(confirmedTasks);
    }

    private void validateLength(
            String value,
            int maximumLength
    ) {

        if (value != null
                && value.strip().length() > maximumLength) {

            throw new IllegalArgumentException(
                    "Maximum field length exceeded."
            );
        }
    }

    private String clean(String value) {

        if (blank(value)) {
            return null;
        }

        return value.strip();
    }

    private boolean blank(String text) {

        return text == null || text.isBlank();
    }
}