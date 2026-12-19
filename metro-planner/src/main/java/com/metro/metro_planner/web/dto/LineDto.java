package com.metro.metro_planner.web.dto;

import java.math.BigDecimal;

public record LineDto(
        Long id,
        String code,
        String name,
        BigDecimal lengthKm
) {}