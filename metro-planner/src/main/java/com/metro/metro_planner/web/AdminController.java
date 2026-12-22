package com.metro.metro_planner.web;

import com.metro.metro_planner.domain.*;
import com.metro.metro_planner.repository.*;
import com.metro.metro_planner.service.AdminVersionService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminVersionService adminService;
    private final AppUserRepository userRepo;
    private final PlanVersionRepository versionRepo;

    public AdminController(AdminVersionService adminService,
                           AppUserRepository userRepo,
                           PlanVersionRepository versionRepo) {
        this.adminService = adminService;
        this.userRepo = userRepo;
        this.versionRepo = versionRepo;
    }

    private Long currentUserId(Authentication auth) {
        if (auth == null) return null;
        return userRepo.findByEmail(auth.getName()).map(AppUser::getId).orElse(null);
    }

    @PostMapping("/versions/{id}/clone")
    public PlanVersion clone(@PathVariable Long id,
                             @RequestParam String newLabel,
                             Authentication auth) {
        return adminService.cloneVersion(id, newLabel, currentUserId(auth));
    }

    @PostMapping("/versions/{id}/publish")
    public PlanVersion publish(@PathVariable Long id, Authentication auth) {
        return adminService.publish(id, currentUserId(auth));
    }
}