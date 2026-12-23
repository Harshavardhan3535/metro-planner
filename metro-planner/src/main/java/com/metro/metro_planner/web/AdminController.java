package com.metro.metro_planner.web;

import com.metro.metro_planner.domain.AppUser;
import com.metro.metro_planner.domain.PlanVersion;
import com.metro.metro_planner.repository.AppUserRepository;
import com.metro.metro_planner.service.AdminVersionService;
import com.metro.metro_planner.web.dto.AdminVersionDto;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminVersionService adminService;
    private final AppUserRepository userRepo;

    public AdminController(AdminVersionService adminService, AppUserRepository userRepo) {
        this.adminService = adminService;
        this.userRepo = userRepo;
    }

    private Long currentUserId(Authentication auth) {
        if (auth == null) return null;
        return userRepo.findByEmail(auth.getName()).map(AppUser::getId).orElse(null);
    }

    private AdminVersionDto toDto(PlanVersion v) {
        return new AdminVersionDto(
                v.getId(),
                v.getCity().getId(),
                v.getLabel(),
                v.getStatus().name(),
                v.getOrigin().name(),
                v.getSourceUrl(),
                v.getCapturedOn(),
                v.getPublishedAt(),
                v.getNotes());
    }

    @PostMapping("/versions/{id}/clone")
    public AdminVersionDto clone(@PathVariable Long id,
                                 @RequestParam String newLabel,
                                 Authentication auth) {
        return toDto(adminService.cloneVersion(id, newLabel, currentUserId(auth)));
    }

    @PostMapping("/versions/{id}/publish")
    public AdminVersionDto publish(@PathVariable Long id, Authentication auth) {
        return toDto(adminService.publish(id, currentUserId(auth)));
    }
}