package com.estimateai.dashboard.api;

import com.estimateai.common.web.ApiSuccessResponse;
import com.estimateai.dashboard.dto.DashboardResponse;
import com.estimateai.dashboard.service.DashboardService;
import com.estimateai.security.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public ApiSuccessResponse<DashboardResponse> dashboard(@AuthenticationPrincipal AuthenticatedUser principal) {
        return ApiSuccessResponse.of(dashboardService.load(principal));
    }
}
