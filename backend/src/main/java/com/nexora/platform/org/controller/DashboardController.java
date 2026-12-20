package com.nexora.platform.org.controller;

import com.nexora.platform.org.service.DashboardService;
import com.nexora.platform.security.PermissionEvaluatorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@Tag(name = "Dashboard", description = "Role-adaptive executive and workforce overview metrics")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    @Operation(summary = "Get executive workforce summary for current tenant")
    public DashboardService.DashboardSummary summary() {
        return dashboardService.getSummary(PermissionEvaluatorService.requireUser());
    }
}
