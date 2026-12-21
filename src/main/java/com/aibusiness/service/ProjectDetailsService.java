package com.aibusiness.service;

import com.aibusiness.dto.ProjectDetails;
import com.aibusiness.dto.TaskDetails;

import com.aibusiness.entity.Customer;
import com.aibusiness.entity.Project;
import com.aibusiness.entity.RenovationTask;

import com.aibusiness.repository.ProjectRepository;
import com.aibusiness.repository.RenovationTaskRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class ProjectDetailsService {

    private final ProjectRepository projectRepository;

    private final RenovationTaskRepository taskRepository;

    public ProjectDetailsService(
            ProjectRepository projectRepository,
            RenovationTaskRepository taskRepository
    ) {

        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
    }

    @Transactional(readOnly = true)
    public Optional<ProjectDetails> getProjectDetails(
            UUID companyId,
            UUID projectId
    ) {

        Objects.requireNonNull(
                companyId,
                "Company ID is required."
        );

        Objects.requireNonNull(
                projectId,
                "Project ID is required."
        );

        // Retrieve a project belonging to this company

        Optional<Project> result =
                projectRepository.findByIdAndCompany_Id(
                        projectId,
                        companyId
                );

        if (result.isEmpty()) {

            return Optional.empty();
        }

        Project project = result.get();

        // Retrieve customer information

        Customer customer = project.getCustomer();

        // Verify customer ownership

        if (!companyId.equals(
                customer.getCompany().getId()
        )) {

            return Optional.empty();
        }

        // Retrieve renovation tasks in their original order

        List<RenovationTask> renovationTasks =
                taskRepository
                        .findAllByCompany_IdAndProject_IdOrderByPositionAsc(
                                companyId,
                                projectId
                        );

        // Convert database entities into DTOs

        List<TaskDetails> tasks = renovationTasks.stream()

                .map(task -> new TaskDetails(
                        task.getId(),
                        task.getDescription(),
                        task.getPosition(),
                        task.getStatus()
                ))

                .toList();

        // Create the complete project response

        ProjectDetails details = new ProjectDetails(

                project.getId(),

                customer.getId(),

                customer.getName(),

                customer.getEmail(),

                customer.getPhone(),

                project.getProjectType(),

                project.getBudget(),

                project.getLocation(),

                project.getTimeline(),

                project.getMaterials(),

                project.getStatus(),

                project.getCreatedAt(),

                project.getUpdatedAt(),

                tasks
        );

        return Optional.of(details);
    }
}