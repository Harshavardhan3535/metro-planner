package com.metro.metro_planner.web.dto;

public record StationResponse(Long id, String canonicalName, String normalizedName, Long cityId) {}