package com.aibusiness;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LeadMemory {

    // Customer information
    private String name;
    private String project;
    private String budget;
    private String location;
    private String timeline;
    private String materials;
    private String email;
    private String phone;

    // Renovation tasks
    private final Set<String> tasks =
            new LinkedHashSet<>();

    // Update customer information
    public void update(LeadDraft draft) {

        if (draft == null) {
            return;
        }

        if (hasValue(draft.name())) {
            name = draft.name();
        }

        if (hasValue(draft.project())) {
            project = draft.project();
        }

        if (hasValue(draft.budget())) {
            budget = draft.budget();
        }

        if (hasValue(draft.location())) {
            location = draft.location();
        }

        if (hasValue(draft.timeline())) {
            timeline = draft.timeline();
        }

        if (hasValue(draft.materials())) {
            materials = draft.materials();
        }

        if (hasValue(draft.email())) {
            email = draft.email();
        }

        if (hasValue(draft.phone())) {
            phone = draft.phone();
        }

        // Add newly extracted renovation tasks
        for (String task : draft.tasks()) {

            addTask(task);
        }
    }

    // Add a task while preventing duplicates
    private void addTask(String task) {

        if (!hasValue(task)) {
            return;
        }

        String cleanedTask = task.strip()
                .replaceAll("\\s+", " ");

        if (cleanedTask.length() > 200) {
            return;
        }

        boolean alreadyExists = tasks.stream()
                .anyMatch(existingTask ->
                        existingTask.equalsIgnoreCase(cleanedTask)
                );

        if (!alreadyExists) {

            tasks.add(cleanedTask);
        }
    }

    // Detect and process task cancellation
    public boolean processTaskCancellation(String message) {

        if (!hasValue(message)) {
            return false;
        }

        String text = normalize(message);

        Pattern pattern = Pattern.compile(
                "^(?:actually,?\\s+)?"
                        + "(?:i\\s+)?"
                        + "(?:no longer want to|"
                        + "don't want to|"
                        + "do not want to|"
                        + "cancel the task of|"
                        + "remove the task of)"
                        + "\\s+(.+?)"
                        + "(?:\\s+anymore)?"
                        + "[.!]?$",
                Pattern.CASE_INSENSITIVE
        );

        Matcher matcher = pattern.matcher(text);

        if (!matcher.matches()) {
            return false;
        }

        String taskToRemove =
                matcher.group(1).strip();

        boolean removed = tasks.removeIf(
                existingTask ->
                        existingTask.equalsIgnoreCase(taskToRemove)
        );

        if (removed) {

            System.out.println(
                    "Task removed: " + taskToRemove
            );
        }

        return removed;
    }

    // Detect and process task replacement
    public boolean processTaskReplacement(String message) {

        if (!hasValue(message)) {
            return false;
        }

        String text = normalize(message);

        String newTask;
        String oldTask;

        // Example:
        // I want to install ceramic flooring
        // instead of install wooden flooring.

        Pattern firstPattern = Pattern.compile(
                "^(?:actually,?\\s+)?"
                        + "(?:i want to|i would like to|i'd like to)"
                        + "\\s+(.+?)"
                        + "\\s+instead of\\s+"
                        + "(.+?)[.!]?$",
                Pattern.CASE_INSENSITIVE
        );

        // Example:
        // Instead of install wooden flooring,
        // I want to install ceramic flooring.

        Pattern secondPattern = Pattern.compile(
                "^(?:actually,?\\s+)?"
                        + "instead of\\s+"
                        + "(.+?),\\s*"
                        + "(?:i want to|i would like to|i'd like to)"
                        + "\\s+(.+?)[.!]?$",
                Pattern.CASE_INSENSITIVE
        );

        Matcher firstMatcher =
                firstPattern.matcher(text);

        Matcher secondMatcher =
                secondPattern.matcher(text);

        if (firstMatcher.matches()) {

            newTask = firstMatcher.group(1).strip();

            oldTask = firstMatcher.group(2).strip();

        } else if (secondMatcher.matches()) {

            oldTask = secondMatcher.group(1).strip();

            newTask = secondMatcher.group(2).strip();

        } else {

            return false;
        }

        // Validate replacement
        if (!hasValue(newTask)
                || !hasValue(oldTask)
                || newTask.length() > 200
                || newTask.equalsIgnoreCase(oldTask)) {

            return false;
        }

        // Check whether the original task exists
        boolean taskExists = tasks.stream()
                .anyMatch(existingTask ->
                        existingTask.equalsIgnoreCase(oldTask)
                );

        if (!taskExists) {
            return false;
        }

        // Remove the original task
        tasks.removeIf(
                existingTask ->
                        existingTask.equalsIgnoreCase(oldTask)
        );

        // Add the replacement task
        addTask(newTask);

        System.out.println(
                "Task replaced: "
                        + oldTask
                        + " -> "
                        + newTask
        );

        return true;
    }

    // Detect unsupported task changes
    public boolean isTaskChangeRequest(String message) {

        if (!hasValue(message)) {
            return false;
        }

        String text = normalize(message);

        Pattern pattern = Pattern.compile(
                "^(?:actually,?\\s+)?"
                        + "(?:i\\s+)?"
                        + "(?:no longer want to|"
                        + "don't want to|"
                        + "do not want to|"
                        + "cancel the task of|"
                        + "remove the task of|"
                        + "instead of)\\b"
                        + "|\\binstead of\\b",
                Pattern.CASE_INSENSITIVE
        );

        return pattern.matcher(text).find();
    }

    // Normalize customer messages
    private String normalize(String message) {

        return message.strip()
                .replace('’', '\'')
                .replaceAll("\\s+", " ");
    }

    // Check whether a value contains information
    private boolean hasValue(String value) {

        return value != null && !value.isBlank();
    }

    // Convert customer memory into a lead draft
    public LeadDraft toDraft() {

        return new LeadDraft(
                name,
                budget,
                project,
                location,
                timeline,
                materials,
                email,
                phone,
                List.copyOf(tasks)
        );
    }

    // Return the number of stored tasks
    public int getTaskCount() {

        return tasks.size();
    }

    // Clear all customer information
    public void clear() {

        name = null;
        project = null;
        budget = null;
        location = null;
        timeline = null;
        materials = null;
        email = null;
        phone = null;

        tasks.clear();
    }
}