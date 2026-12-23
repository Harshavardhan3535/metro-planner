package com.metro.metro_planner.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AliasRequest(@NotBlank @Size(max = 200) String aliasName) {}