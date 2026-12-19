package com.metro.metro_planner.web.dto;

import java.time.LocalDate;

public record VersionDto(
        Long id,
        Long cityId,
        String label,
        String status,
        String origin,
        String sourceUrl,
        LocalDate capturedOn
) {}