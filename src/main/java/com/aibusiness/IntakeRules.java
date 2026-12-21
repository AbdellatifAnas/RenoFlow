package com.aibusiness;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

final class IntakeRules {
    private IntakeRules() {}

    // Only infer a label from an explicit positive renovation request.
    private static final Pattern ROOM = Pattern.compile(
        "(?i)\\b(?:thinking about renovating|planning to renovate|want to renovate|would like to renovate|need to renovate|want to remodel|plan to renovate) " +
        "(?:my|our|the|a) (bathroom|kitchen|bedroom|living room)\\b");
    private static final Pattern NEGATIVE = Pattern.compile(
        "(?i)\\b(?:no|not|never|don't|isn't|aren't|wasn't|without|instead|avoid|except)\\b");
    private static final Pattern OPEN = Pattern.compile(
        "(?i)\\b(?:haven't decided on (?:my|our|a|the) budget|haven't set (?:my|our|a|the) budget|no budget yet|budget (?:is )?(?:undecided|unknown|not set)|(?:prefer not to|don't want to) (?:share|discuss) (?:my|our|the) budget)\\b");
    private static final Pattern AMOUNT = Pattern.compile(
        "(?i)\\b(?:budget|spend|allocate|afford)\\b[^.!?0-9]{0,30}[0-9]|[$€£]\\s*[0-9]|[0-9]\\s*(?:USD|PLN|EUR|GBP)\\b");
    private static final Pattern ASK = Pattern.compile(
        "(?i)\\b(?:budget|spend|allocate|afford|price range|how much|cost limit|funds|investment)\\b");

    private static String normalize(String s) {
        return s.replace('’', '\'').strip().replaceAll("\\s+", " ");
    }

    static boolean budgetOnHold(List<ChatMessage> messages) {
        boolean hold = false;
        for (ChatMessage m : messages) {
            if (!"user".equals(m.role())) continue;
            String text = normalize(m.content());
            var open = OPEN.matcher(text);
            var amount = AMOUNT.matcher(text);
            int lastOpen = -1, lastAmount = -1;
            while (open.find()) lastOpen = open.start();
            while (amount.find()) lastAmount = amount.start();
            if (lastOpen >= 0 || lastAmount >= 0) hold = lastOpen > lastAmount;
        }
        return hold;
    }

    static String reply(List<ChatMessage> messages, String answer) {
        if (!budgetOnHold(messages) || !answer.contains("?") || !ASK.matcher(answer).find())
            return answer;
        String latest = normalize(messages.get(messages.size()-1).content());
        if (!OPEN.matcher(latest).find())
            return "Thanks for the details. You can add anything else or review your inquiry.";
        return "We can leave the budget open. What would you like to change about the room?";
    }

    static String project(List<ChatMessage> customers, String verified) {
        if (customers.isEmpty()) return verified;
        String text = normalize(customers.get(customers.size()-1).content());
        var match = ROOM.matcher(text);
        if (!match.find() || NEGATIVE.matcher(text).find()) return verified;
        String original = match.group();
        String room = match.group(1).toLowerCase(Locale.ROOT);
        if (match.find() || text.matches("(?i).*\\b(?:and|or) (?:my |our |the |a )?(?:kitchen|bathroom|bedroom|living room)\\b.*"))
            return verified;
        if (verified != null && !verified.equalsIgnoreCase(room)
                && !verified.equalsIgnoreCase(original)) return verified;
        return Character.toUpperCase(room.charAt(0)) + room.substring(1) + " renovation";
    }
}
