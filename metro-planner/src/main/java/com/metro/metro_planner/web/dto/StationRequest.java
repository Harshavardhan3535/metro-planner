package com.metro.metro_planner.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StationRequest(@NotBlank @Size(max = 200) String canonicalName) {}