package com.aibusiness.dto;

import com.aibusiness.entity.TaskStatus;

import java.util.UUID;

public record TaskDetails(

        UUID taskId,

        String description,

        int position,

        TaskStatus status

) {
}