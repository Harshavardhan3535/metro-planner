package com.metro.metro_planner.web;

import com.metro.metro_planner.domain.PlanVersion;
import com.metro.metro_planner.repository.PlanVersionRepository;
import com.metro.metro_planner.repository.StationRepository;
import com.metro.metro_planner.web.dto.StationDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/versions/{versionId}/stations")
public class StationController {

    private final StationRepository stationRepo;
    private final PlanVersionRepository versionRepo;

    public StationController(StationRepository stationRepo,
                             PlanVersionRepository versionRepo) {
        this.stationRepo = stationRepo;
        this.versionRepo = versionRepo;
    }

    @GetMapping
    public Page<StationDto> search(
            @PathVariable Long versionId,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        PlanVersion v = versionRepo.findById(versionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Version not found"));
        if (v.getStatus() != PlanVersion.Status.PUBLISHED) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Version is not published");
        }

        int safeSize = Math.min(Math.max(size, 1), 100);
        PageRequest pageable = PageRequest.of(Math.max(page, 0), safeSize,
                Sort.by("canonicalName").ascending());

        String cleaned = q == null || q.isBlank() ? null : q.trim()
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");

        if (cleaned == null) {
            return stationRepo.searchByVersionNoFilter(versionId, pageable)
                    .map(s -> new StationDto(s.getId(), s.getCanonicalName(), s.getNormalizedName()));
        } else {
            return stationRepo.searchByVersionWithFilter(versionId, cleaned, pageable)
                    .map(s -> new StationDto(s.getId(), s.getCanonicalName(), s.getNormalizedName()));
        }
    }
}