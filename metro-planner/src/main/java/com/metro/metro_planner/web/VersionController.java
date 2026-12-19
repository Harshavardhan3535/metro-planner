package com.metro.metro_planner.web;

import com.metro.metro_planner.domain.PlanVersion;
import com.metro.metro_planner.repository.LineRepository;
import com.metro.metro_planner.repository.PlanVersionRepository;
import com.metro.metro_planner.web.dto.LineDto;
import com.metro.metro_planner.web.dto.VersionDto;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api")
public class VersionController {

    private final PlanVersionRepository versionRepo;
    private final LineRepository lineRepo;

    public VersionController(PlanVersionRepository versionRepo,
                             LineRepository lineRepo) {
        this.versionRepo = versionRepo;
        this.lineRepo = lineRepo;
    }

    @GetMapping("/cities/{cityId}/versions")
    public List<VersionDto> versionsForCity(@PathVariable Long cityId) {
        return versionRepo.findByCityId(cityId).stream()
                .map(v -> new VersionDto(
                        v.getId(), v.getCity().getId(), v.getLabel(),
                        v.getStatus().name(), v.getOrigin().name(),
                        v.getSourceUrl(), v.getCapturedOn()))
                .toList();
    }

    @GetMapping("/versions/{versionId}/lines")
    public List<LineDto> linesForVersion(@PathVariable Long versionId) {
        if (!versionRepo.existsById(versionId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Version not found");
        }
        return lineRepo.findByVersionIdOrderByCodeAsc(versionId).stream()
                .map(l -> new LineDto(l.getId(), l.getCode(), l.getName(), l.getLengthKm()))
                .toList();
    }
}