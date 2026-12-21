package com.aibusiness.repository;

import com.aibusiness.dto.DashboardStats;
import com.aibusiness.dto.InquirySummary;
import com.aibusiness.dto.ProjectStatusCount;

import com.aibusiness.entity.Project;
import com.aibusiness.entity.ProjectStatus;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectRepository
        extends JpaRepository<Project, UUID> {

    List<Project> findAllByCompany_IdOrderByCreatedAtDesc(
            UUID companyId
    );

    List<Project> findAllByCompany_IdAndCustomer_Id(
            UUID companyId,
            UUID customerId
    );

    Optional<Project> findByIdAndCompany_Id(
            UUID projectId,
            UUID companyId
    );

    List<Project> findAllByCompany_IdAndStatus(
            UUID companyId,
            ProjectStatus status
    );

    long countByCompany_Id(UUID companyId);

    long countByCompany_IdAndStatus(
            UUID companyId,
            ProjectStatus status
    );

    // Dashboard statistics

    @Query("""
            SELECT new com.aibusiness.dto.ProjectStatusCount(
                p.status,
                COUNT(p)
            )
            FROM Project p
            WHERE p.company.id = :companyId
            GROUP BY p.status
            """)
    List<ProjectStatusCount> countProjectsByStatus(
            @Param("companyId") UUID companyId
    );

    // Recent customer inquiries

    @Query("""
            SELECT new com.aibusiness.dto.InquirySummary(
                p.id,
                c.name,
                p.projectType,
                p.budget,
                p.location,
                p.timeline,
                p.status,
                p.createdAt
            )
            FROM Project p
            JOIN p.customer c
            WHERE p.company.id = :companyId
            AND c.company.id = :companyId
            ORDER BY p.createdAt DESC, p.id DESC
            """)
    List<InquirySummary> findRecentInquiries(
            @Param("companyId") UUID companyId,
            Pageable pageable
    );
}