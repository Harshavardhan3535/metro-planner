package com.metro.metro_planner.service;

import com.metro.metro_planner.domain.AuditLog;
import com.metro.metro_planner.repository.AppUserRepository;
import com.metro.metro_planner.repository.AuditLogRepository;
import com.metro.metro_planner.repository.PlanVersionRepository;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuditLogServiceTest {

    private final AuditLogRepository repo = mock(AuditLogRepository.class);
    private final AppUserRepository userRepo = mock(AppUserRepository.class);
    private final PlanVersionRepository versionRepo = mock(PlanVersionRepository.class);
    private final AuditLogService svc = new AuditLogService(repo, userRepo, versionRepo);

    @Test
    void record_withNullUser_savesRow() {
        svc.record(null, "TEST", "entity", 1L, null, "details");
        verify(repo).save(any(AuditLog.class));
        verifyNoInteractions(userRepo);
        verifyNoInteractions(versionRepo);
    }

    @Test
    void record_withUserAndVersion_savesRow() {
        svc.record(99L, "CLONE_VERSION", "plan_version", 2L, 2L, "cloned from 1");
        verify(repo).save(any(AuditLog.class));
        verify(userRepo).findById(99L);
        verify(versionRepo).findById(2L);
    }
}