package com.metro.metro_planner.service;

import com.metro.metro_planner.domain.AppUser;
import com.metro.metro_planner.domain.AuditLog;
import com.metro.metro_planner.domain.PlanVersion;
import com.metro.metro_planner.repository.AppUserRepository;
import com.metro.metro_planner.repository.AuditLogRepository;
import com.metro.metro_planner.repository.PlanVersionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogService {

    private final AuditLogRepository auditRepo;
    private final AppUserRepository userRepo;
    private final PlanVersionRepository versionRepo;

    public AuditLogService(AuditLogRepository auditRepo,
                           AppUserRepository userRepo,
                           PlanVersionRepository versionRepo) {
        this.auditRepo = auditRepo;
        this.userRepo = userRepo;
        this.versionRepo = versionRepo;
    }

    /** Records an admin action. userId may be null (system). versionId may be null (not version-scoped). */
    @Transactional
    public void record(Long userId, String action, String entityType, Long entityId,
                       Long versionId, String details) {
        AppUser user = userId == null ? null : userRepo.findById(userId).orElse(null);
        PlanVersion version = versionId == null ? null : versionRepo.findById(versionId).orElse(null);
        auditRepo.save(new AuditLog(user, action, entityType, entityId, version, details));
    }
}