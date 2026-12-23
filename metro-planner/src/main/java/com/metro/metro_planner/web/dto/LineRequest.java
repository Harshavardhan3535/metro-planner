package com.metro.metro_planner.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record LineRequest(
        @NotBlank @Size(max = 20) String code,
        @NotBlank @Size(max = 200) String name,
        BigDecimal lengthKm
) {}