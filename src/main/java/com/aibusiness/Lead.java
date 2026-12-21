package com.aibusiness;

import java.util.List;

public record Lead(

        String id,
        String name,
        String budget,
        String project,
        String createdAt,
        String location,
        String timeline,
        String materials,
        String email,
        String phone,
        List<String> tasks

) {

    public Lead {

        tasks = tasks == null
                ? List.of()
                : List.copyOf(tasks);
    }

    public Lead(
            String id,
            String name,
            String budget,
            String project,
            String createdAt
    ) {

        this(
                id,
                name,
                budget,
                project,
                createdAt,
                null,
                null,
                null,
                null,
                null,
                List.of()
        );
    }

    public Lead(
            String id,
            String name,
            String budget,
            String project,
            String createdAt,
            String location,
            String timeline,
            String materials,
            String email,
            String phone
    ) {

        this(
                id,
                name,
                budget,
                project,
                createdAt,
                location,
                timeline,
                materials,
                email,
                phone,
                List.of()
        );
    }
}