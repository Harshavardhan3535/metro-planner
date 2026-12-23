package com.metro.metro_planner.web.dto;

import java.time.Instant;
import java.time.LocalDate;

public record AdminVersionDto(
        Long id,
        Long cityId,
        String label,
        String status,
        String origin,
        String sourceUrl,
        LocalDate capturedOn,
        Instant publishedAt,
        String notes
) {}