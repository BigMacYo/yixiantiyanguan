package com.example.yxtyg.controller;

import com.example.yxtyg.dto.ApiResponse;
import com.example.yxtyg.dto.DashboardSummary;
import com.example.yxtyg.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Dashboard API for status cards and charts. */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final DashboardService dashboardService;

    /**
     * Creates the dashboard controller.
     *
     * @param dashboardService dashboard service
     */
    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /**
     * Returns summary metrics visible to the current user.
     *
     * @param userId current user id
     * @param role current role
     * @return summary metrics
     */
    @GetMapping("/summary")
    public ApiResponse<DashboardSummary> summary(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-Role") String role) {
        return ApiResponse.ok(dashboardService.summary(role, userId));
    }
}
