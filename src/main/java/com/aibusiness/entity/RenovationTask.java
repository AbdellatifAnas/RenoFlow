package com.aibusiness.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "renovation_tasks", schema = "public")
public class RenovationTask {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "company_id",
            nullable = false,
            updatable = false
    )
    private Company company;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "project_id",
            nullable = false,
            updatable = false
    )
    private Project project;

    @Column(name = "description", nullable = false, length = 200)
    private String description;

    @Column(name = "position", nullable = false)
    private int position;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private TaskStatus status = TaskStatus.REQUESTED;

    @Column(
            name = "created_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private Instant createdAt;

    @Column(
            name = "updated_at",
            nullable = false,
            insertable = false
    )
    private Instant updatedAt;

    protected RenovationTask() {
    }

    public RenovationTask(
            Project project,
            String description,
            int position
    ) {

        this.project = Objects.requireNonNull(
                project,
                "Project is required."
        );

        this.company = Objects.requireNonNull(
                project.getCompany(),
                "Project must belong to a company."
        );

        setDescription(description);

        setPosition(position);

        this.status = TaskStatus.REQUESTED;
    }

    public UUID getId() {
        return id;
    }

    public Company getCompany() {
        return company;
    }

    public Project getProject() {
        return project;
    }

    public String getDescription() {
        return description;
    }

    public int getPosition() {
        return position;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setDescription(String description) {

        if (description == null || description.isBlank()) {

            throw new IllegalArgumentException(
                    "Task description is required."
            );
        }

        String cleanedDescription = description.strip();

        if (cleanedDescription.length() > 200) {

            throw new IllegalArgumentException(
                    "Task description cannot exceed 200 characters."
            );
        }

        this.description = cleanedDescription;
    }

    public void setPosition(int position) {

        if (position < 1) {

            throw new IllegalArgumentException(
                    "Task position must be greater than zero."
            );
        }

        this.position = position;
    }

    public void setStatus(TaskStatus status) {

        this.status = Objects.requireNonNull(
                status,
                "Task status is required."
        );
    }

    @PreUpdate
    private void updateTimestamp() {
        this.updatedAt = Instant.now();
    }
}