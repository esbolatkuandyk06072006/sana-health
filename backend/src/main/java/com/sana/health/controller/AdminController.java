package com.sana.health.controller;

import com.sana.health.dto.ClinicalDtos.AdminStatsDto;
import com.sana.health.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Dashboard", description = "Аналитика клиники, аудит записей и рецептов (только ADMIN)")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/stats")
    @Operation(summary = "Сводная статистика и аудит клиники Sana")
    public AdminStatsDto stats() {
        return adminService.getClinicStats();
    }
}
