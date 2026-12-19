package com.metro.metro_planner.web.dto;

public record StationDto(
        Long id,
        String canonicalName,
        String normalizedName
) {}