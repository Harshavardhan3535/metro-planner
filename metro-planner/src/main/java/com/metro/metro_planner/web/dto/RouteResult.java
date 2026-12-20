package com.metro.metro_planner.web.dto;

import java.math.BigDecimal;
import java.util.List;

public record RouteResult(
        String mode,
        List<Leg> legs,
        List<String> transferPoints,
        int totalStops,
        int totalTransfers,
        Estimated estimatedFare,
        Estimated estimatedTravelTime
) {
    public record Leg(
            String lineCode,
            List<Stop> stations
    ) {}
//    public record Stop(
//            Long stationId,
//            String stationName,
//            int sequence
//    ) {}
    public record Stop(Long stationId, String stationName, int sequence) {}
 // sequence = 1-based position in the overall route (not position on the line)
    public record Estimated(
            String value,
            String currency,
            String basis,
            String note
    ) {}
}
