package com.metro.metro_planner.web;

import com.metro.metro_planner.domain.AuditLog;
import com.metro.metro_planner.repository.AuditLogRepository;
import com.metro.metro_planner.web.dto.AuditLogDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/audit")
public class AdminAuditController {

    private final AuditLogRepository auditRepo;

    public AdminAuditController(AuditLogRepository auditRepo) {
        this.auditRepo = auditRepo;
    }

    @GetMapping
    public PagedModel<AuditLogDto> list(@RequestParam(required = false) Long versionId,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        PageRequest pr = PageRequest.of(Math.max(page, 0), safeSize,
                Sort.by("createdAt").descending());
        Page<AuditLog> pageData = versionId == null
                ? auditRepo.findAllByOrderByCreatedAtDesc(pr)
                : auditRepo.findByVersionId(versionId, pr);
        return new PagedModel<>(pageData.map(this::toDto));
    }

    private AuditLogDto toDto(AuditLog a) {
        Long userId = a.getUser() == null ? null : a.getUser().getId();
        String email = a.getUser() == null ? null : a.getUser().getEmail();
        Long versionId = a.getVersion() == null ? null : a.getVersion().getId();
        return new AuditLogDto(
                a.getId(), userId, email,
                a.getAction(), a.getEntityType(), a.getEntityId(),
                versionId, a.getDetails(), a.getCreatedAt());
    }
}