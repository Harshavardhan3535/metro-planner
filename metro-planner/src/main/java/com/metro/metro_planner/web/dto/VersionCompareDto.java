package com.metro.metro_planner.web.dto;

import java.math.BigDecimal;
import java.util.List;

public record VersionCompareDto(
        VersionRef base,
        VersionRef target,
        List<LineChange> linesAdded,
        List<LineChange> linesRemoved,
        List<LineChange> linesModified,
        List<StationChange> stationsAdded,
        List<StationChange> stationsRemoved,
        List<StationMove> stationsMoved
) {
    public record VersionRef(Long id, String label, String origin, String status) {}
    public record LineChange(Long id, String code, String name, BigDecimal lengthKm) {}
    public record StationChange(Long stationId, String canonicalName, String normalizedName, List<String> lines) {}
    public record StationMove(Long stationId, String canonicalName, String lineCode, int baseSequence, int targetSequence) {}
}