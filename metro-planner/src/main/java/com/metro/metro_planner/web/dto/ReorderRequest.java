package com.metro.metro_planner.web.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record ReorderRequest(@NotEmpty List<Long> stationIds) {}