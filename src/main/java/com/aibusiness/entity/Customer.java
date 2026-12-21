package com.aibusiness.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "customers", schema = "public")
public class Customer {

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

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "email", length = 254)
    private String email;

    @Column(name = "phone", length = 50)
    private String phone;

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

    protected Customer() {
    }

    public Customer(
            Company company,
            String name,
            String email,
            String phone
    ) {

        this.company = Objects.requireNonNull(
                company,
                "Company is required."
        );

        setName(name);

        setContactDetails(email, phone);
    }

    public UUID getId() {
        return id;
    }

    public Company getCompany() {
        return company;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setName(String name) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Customer name is required."
            );
        }

        String cleanedName = name.strip();

        if (cleanedName.length() > 150) {
            throw new IllegalArgumentException(
                    "Customer name cannot exceed 150 characters."
            );
        }

        this.name = cleanedName;
    }

    public void setContactDetails(
            String email,
            String phone
    ) {

        String cleanedEmail = clean(email);
        String cleanedPhone = clean(phone);

        if (cleanedEmail == null && cleanedPhone == null) {
            throw new IllegalArgumentException(
                    "Email or phone number is required."
            );
        }

        if (cleanedEmail != null && cleanedEmail.length() > 254) {
            throw new IllegalArgumentException(
                    "Email cannot exceed 254 characters."
            );
        }

        if (cleanedPhone != null && cleanedPhone.length() > 50) {
            throw new IllegalArgumentException(
                    "Phone cannot exceed 50 characters."
            );
        }

        this.email = cleanedEmail;
        this.phone = cleanedPhone;
    }

    private String clean(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.strip();
    }

    @jakarta.persistence.PreUpdate
    private void updateTimestamp() {
        this.updatedAt = Instant.now();
    }
}