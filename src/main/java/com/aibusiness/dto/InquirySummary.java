package com.aibusiness.dto;

import com.aibusiness.entity.ProjectStatus;

import java.time.Instant;
import java.util.UUID;

public record InquirySummary(

        UUID projectId,

        String customerName,

        String projectType,

        String budget,

        String location,

        String timeline,

        ProjectStatus status,

        Instant createdAt

) {
}