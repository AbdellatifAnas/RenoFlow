package com.aibusiness.service;

import com.aibusiness.dto.DashboardStats;
import com.aibusiness.dto.InquirySummary;
import com.aibusiness.dto.ProjectStatusCount;

import com.aibusiness.entity.ProjectStatus;

import com.aibusiness.repository.CustomerRepository;
import com.aibusiness.repository.ProjectRepository;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class DashboardService {

    private final CustomerRepository customerRepository;

    private final ProjectRepository projectRepository;

    public DashboardService(
            CustomerRepository customerRepository,
            ProjectRepository projectRepository
    ) {

        this.customerRepository = customerRepository;

        this.projectRepository = projectRepository;
    }

    // Retrieve dashboard statistics

    @Transactional(readOnly = true)
    public DashboardStats getStatistics(UUID companyId) {

        Objects.requireNonNull(
                companyId,
                "Company ID is required."
        );

        long totalCustomers =
                customerRepository.countByCompany_Id(
                        companyId
                );

        List<ProjectStatusCount> results =
                projectRepository.countProjectsByStatus(
                        companyId
                );

        Map<ProjectStatus, Long> counts =
                new EnumMap<>(ProjectStatus.class);

        long totalProjects = 0;

        for (ProjectStatusCount result : results) {

            counts.put(
                    result.status(),
                    result.total()
            );

            totalProjects += result.total();
        }

        return new DashboardStats(

                totalCustomers,

                totalProjects,

                counts.getOrDefault(
                        ProjectStatus.NEW, 0L
                ),

                counts.getOrDefault(
                        ProjectStatus.CONTACTED, 0L
                ),

                counts.getOrDefault(
                        ProjectStatus.QUALIFIED, 0L
                ),

                counts.getOrDefault(
                        ProjectStatus.QUOTED, 0L
                ),

                counts.getOrDefault(
                        ProjectStatus.ACCEPTED, 0L
                ),

                counts.getOrDefault(
                        ProjectStatus.IN_PROGRESS, 0L
                ),

                counts.getOrDefault(
                        ProjectStatus.COMPLETED, 0L
                ),

                counts.getOrDefault(
                        ProjectStatus.CANCELLED, 0L
                )
        );
    }

    // Retrieve recent renovation inquiries

    @Transactional(readOnly = true)
    public List<InquirySummary> getRecentInquiries(
            UUID companyId,
            int page,
            int size
    ) {

        Objects.requireNonNull(
                companyId,
                "Company ID is required."
        );

        if (page < 0) {

            throw new IllegalArgumentException(
                    "Page number cannot be negative."
            );
        }

        if (size < 1 || size > 100) {

            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100."
            );
        }

        PageRequest pageRequest =
                PageRequest.of(page, size);

        return projectRepository.findRecentInquiries(
                companyId,
                pageRequest
        );
    }
}