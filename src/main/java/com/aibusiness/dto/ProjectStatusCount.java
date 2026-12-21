package com.aibusiness.dto;

import com.aibusiness.entity.ProjectStatus;

public record ProjectStatusCount(

        ProjectStatus status,

        Long total

) {
}