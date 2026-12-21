package com.aibusiness;

import java.util.List;

public record LeadDraft(

        String name,
        String budget,
        String project,
        String location,
        String timeline,
        String materials,
        String email,
        String phone,
        List<String> tasks

) {

    public LeadDraft {

        tasks = tasks == null
                ? List.of()
                : List.copyOf(tasks);
    }

    public LeadDraft(
            String name,
            String budget,
            String project
    ) {

        this(
                name,
                budget,
                project,
                null,
                null,
                null,
                null,
                null,
                List.of()
        );
    }

    public LeadDraft(
            String name,
            String budget,
            String project,
            String location,
            String timeline,
            String materials,
            String email,
            String phone
    ) {

        this(
                name,
                budget,
                project,
                location,
                timeline,
                materials,
                email,
                phone,
                List.of()
        );
    }
}