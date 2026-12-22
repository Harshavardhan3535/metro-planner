package com.metro.metro_planner.web.dto;

import java.time.Instant;

public record AuditLogDto(
        Long id,
        Long userId,
        String userEmail,
        String action,
        String entityType,
        Long entityId,
        Long versionId,
        String details,
        Instant createdAt
) {}