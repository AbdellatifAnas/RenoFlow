package com.aibusiness.dto;

public record DashboardStats(

        long totalCustomers,

        long totalProjects,

        long newProjects,

        long contactedProjects,

        long qualifiedProjects,

        long quotedProjects,

        long acceptedProjects,

        long inProgressProjects,

        long completedProjects,

        long cancelledProjects

) {
}