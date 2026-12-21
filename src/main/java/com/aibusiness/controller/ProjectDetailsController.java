package com.aibusiness.controller;

import com.aibusiness.dto.ProjectDetails;

import com.aibusiness.service.ProjectDetailsService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/api/dashboard/projects")
@ConditionalOnProperty(
        name = "renoflow.dashboard.enabled",
        havingValue = "true"
)
public class ProjectDetailsController {

    private final ProjectDetailsService projectDetailsService;

    private final UUID companyId;

    public ProjectDetailsController(

            ProjectDetailsService projectDetailsService,

            @Value("${renovateflow.company-id}")
            UUID companyId

    ) {

        this.projectDetailsService = projectDetailsService;

        this.companyId = companyId;
    }

    @GetMapping("/{projectId}")
    public ResponseEntity<ProjectDetails> getProjectDetails(

            @PathVariable("projectId")
            UUID projectId

    ) {

        ProjectDetails details =
                projectDetailsService.getProjectDetails(
                        companyId,
                        projectId
                ).orElseThrow(() ->

                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Project not found."
                        )
                );

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .body(details);
    }
}