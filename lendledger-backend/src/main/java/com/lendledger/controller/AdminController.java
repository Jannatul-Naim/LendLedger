package com.lendledger.controller;

import com.lendledger.dto.admin.AdminOverviewResponse;
import com.lendledger.dto.admin.AdminUserResponse;
import com.lendledger.dto.common.PageResponse;
import com.lendledger.service.AdminService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin-only pages. SecurityConfig already allows /api/admin/** only for ROLE_ADMIN.
 * <pre>
 * GET /api/admin/overview
 * GET /api/admin/users?q=&amp;page=0&amp;size=20
 * </pre>
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/overview")
    public AdminOverviewResponse overview() {
        return adminService.overview();
    }

    @GetMapping("/users")
    public PageResponse<AdminUserResponse> users(@RequestParam(required = false) String q,
                                                 @PageableDefault(size = 20) Pageable pageable) {
        return adminService.users(q, pageable);
    }
}
