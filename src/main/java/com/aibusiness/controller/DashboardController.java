package com.aibusiness.controller;

import com.aibusiness.dto.DashboardStats;
import com.aibusiness.dto.InquirySummary;

import com.aibusiness.service.DashboardService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/dashboard")
@ConditionalOnProperty(
        name = "renoflow.dashboard.enabled",
        havingValue = "true"
)
public class DashboardController {

    private final DashboardService dashboardService;

    private final UUID companyId;

    public DashboardController(
            DashboardService dashboardService,

            @Value("${renovateflow.company-id}")
            UUID companyId
    ) {

        this.dashboardService = dashboardService;

        this.companyId = companyId;
    }

    // Dashboard statistics

    @GetMapping("/stats")
    public ResponseEntity<DashboardStats> getStatistics() {

        DashboardStats statistics =
                dashboardService.getStatistics(companyId);

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .body(statistics);
    }

    // Recent customer inquiries

    @GetMapping("/inquiries")
    public ResponseEntity<List<InquirySummary>> getInquiries(

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "10")
            int size
    ) {

        if (page < 0 || size < 1 || size > 100) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination parameters."
            );
        }

        List<InquirySummary> inquiries =
                dashboardService.getRecentInquiries(
                        companyId,
                        page,
                        size
                );

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .body(inquiries);
    }
}