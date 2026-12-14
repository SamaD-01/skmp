package com.samad.skillMapr_api.controllers.api;

import com.samad.skillMapr_api.dto.DashboardResponses;
import com.samad.skillMapr_api.services.DashboardService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Dashboards", description = "Role-specific dashboards")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/platform")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<DashboardResponses.Platform> platform() {
        return ResponseEntity.ok(dashboardService.platform());
    }

    @GetMapping("/company")
    @PreAuthorize("hasRole('COMPANY_ADMIN')")
    public ResponseEntity<DashboardResponses.Company> company() {
        return ResponseEntity.ok(dashboardService.company());
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<DashboardResponses.Me> me() {
        return ResponseEntity.ok(dashboardService.me());
    }
}
