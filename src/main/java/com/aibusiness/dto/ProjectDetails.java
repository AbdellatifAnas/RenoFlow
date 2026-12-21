package com.aibusiness.dto;

import com.aibusiness.entity.ProjectStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ProjectDetails(

        UUID projectId,

        UUID customerId,

        String customerName,

        String email,

        String phone,

        String projectType,

        String budget,

        String location,

        String timeline,

        String materials,

        ProjectStatus status,

        Instant createdAt,

        Instant updatedAt,

        List<TaskDetails> tasks

) {

    public ProjectDetails {

        tasks = tasks == null
                ? List.of()
                : List.copyOf(tasks);
    }
}