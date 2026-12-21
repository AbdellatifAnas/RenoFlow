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
@Table(name = "projects", schema = "public")
public class Project {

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
            name = "customer_id",
            nullable = false,
            updatable = false
    )
    private Customer customer;

    @Column(
            name = "project_type",
            nullable = false,
            length = 500
    )
    private String projectType;

    @Column(name = "budget", length = 500)
    private String budget;

    @Column(name = "location", length = 500)
    private String location;

    @Column(name = "timeline", length = 500)
    private String timeline;

    @Column(name = "materials", length = 500)
    private String materials;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ProjectStatus status = ProjectStatus.NEW;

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

    protected Project() {
    }

    public Project(
            Customer customer,
            String projectType,
            String budget,
            String location,
            String timeline,
            String materials
    ) {

        this.customer = Objects.requireNonNull(
                customer,
                "Customer is required."
        );

        this.company = Objects.requireNonNull(
                customer.getCompany(),
                "Customer must belong to a company."
        );

        setProjectType(projectType);

        this.budget = clean(budget);
        this.location = clean(location);
        this.timeline = clean(timeline);
        this.materials = clean(materials);

        this.status = ProjectStatus.NEW;
    }

    public UUID getId() {
        return id;
    }

    public Company getCompany() {
        return company;
    }

    public Customer getCustomer() {
        return customer;
    }

    public String getProjectType() {
        return projectType;
    }

    public String getBudget() {
        return budget;
    }

    public String getLocation() {
        return location;
    }

    public String getTimeline() {
        return timeline;
    }

    public String getMaterials() {
        return materials;
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setProjectType(String projectType) {

        if (projectType == null || projectType.isBlank()) {

            throw new IllegalArgumentException(
                    "Project type is required."
            );
        }

        this.projectType = clean(projectType);
    }

    public void setBudget(String budget) {
        this.budget = clean(budget);
    }

    public void setLocation(String location) {
        this.location = clean(location);
    }

    public void setTimeline(String timeline) {
        this.timeline = clean(timeline);
    }

    public void setMaterials(String materials) {
        this.materials = clean(materials);
    }

    public void setStatus(ProjectStatus status) {

        this.status = Objects.requireNonNull(
                status,
                "Project status is required."
        );
    }

    private String clean(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        String cleanedValue = value.strip();

        if (cleanedValue.length() > 500) {

            throw new IllegalArgumentException(
                    "Project field cannot exceed 500 characters."
            );
        }

        return cleanedValue;
    }

    @PreUpdate
    private void updateTimestamp() {
        this.updatedAt = Instant.now();
    }
}