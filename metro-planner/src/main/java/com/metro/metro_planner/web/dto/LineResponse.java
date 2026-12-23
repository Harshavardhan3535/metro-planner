package com.metro.metro_planner.web.dto;

import java.math.BigDecimal;

public record LineResponse(Long id, String code, String name, BigDecimal lengthKm, Long versionId) {}