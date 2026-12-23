package com.metro.metro_planner.web;

import com.metro.metro_planner.service.VersionCompareService;
import com.metro.metro_planner.web.dto.VersionCompareDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/versions/compare")
public class VersionCompareController {

    private final VersionCompareService svc;

    public VersionCompareController(VersionCompareService svc) {
        this.svc = svc;
    }

    @GetMapping
    public VersionCompareDto compare(@RequestParam Long base, @RequestParam Long target) {
        return svc.compare(base, target);
    }
}