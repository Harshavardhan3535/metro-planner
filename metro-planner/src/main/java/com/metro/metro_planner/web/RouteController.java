package com.metro.metro_planner.web;

import com.metro.metro_planner.service.RouteQueryService;
import com.metro.metro_planner.web.dto.RouteMode;
import com.metro.metro_planner.web.dto.RouteResult;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/versions/{versionId}/route")
public class RouteController {

    private final RouteQueryService service;

    public RouteController(RouteQueryService service) {
        this.service = service;
    }

    @GetMapping
    public RouteResult route(
            @PathVariable Long versionId,
            @RequestParam Long from,
            @RequestParam Long to,
            @RequestParam(defaultValue = "FEWEST_STOPS") RouteMode mode) {
        return service.findRoute(versionId, from, to, mode);
    }
}