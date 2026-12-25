package com.metro.metro_planner.web;

import com.metro.metro_planner.domain.Line;
import com.metro.metro_planner.domain.PlanVersion;
import com.metro.metro_planner.repository.LineRepository;
import com.metro.metro_planner.repository.LineStationRepository;
import com.metro.metro_planner.repository.PlanVersionRepository;
import com.metro.metro_planner.web.dto.LineDto;
import com.metro.metro_planner.web.dto.LineStationResponse;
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
    private final LineStationRepository lineStationRepo;

    public VersionController(PlanVersionRepository versionRepo,
                             LineRepository lineRepo,
                             LineStationRepository lineStationRepo) {
        this.versionRepo = versionRepo;
        this.lineRepo = lineRepo;
        this.lineStationRepo = lineStationRepo;
    }

    @GetMapping("/cities/{cityId}/versions")
    public List<VersionDto> versionsForCity(@PathVariable Long cityId) {
        return versionRepo.findByCityId(cityId).stream()
                .filter(v -> v.getStatus() == PlanVersion.Status.PUBLISHED)
                .map(v -> new VersionDto(
                        v.getId(), v.getCity().getId(), v.getLabel(),
                        v.getStatus().name(), v.getOrigin().name(),
                        v.getSourceUrl(), v.getCapturedOn()))
                .toList();
    }

    @GetMapping("/versions/{versionId}/lines")
    public List<LineDto> linesForVersion(@PathVariable Long versionId) {
        PlanVersion v = versionRepo.findById(versionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Version not found"));
        if (v.getStatus() != PlanVersion.Status.PUBLISHED) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Version is not published");
        }
        return lineRepo.findByVersionIdOrderByCodeAsc(versionId).stream()
                .map(l -> new LineDto(l.getId(), l.getCode(), l.getName(), l.getLengthKm()))
                .toList();
    }

    @GetMapping("/versions/{versionId}/lines/{lineId}/stations")
    public List<LineStationResponse> lineStations(@PathVariable Long versionId,
                                                  @PathVariable Long lineId) {
        PlanVersion v = versionRepo.findById(versionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Version not found"));
        if (v.getStatus() != PlanVersion.Status.PUBLISHED) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Version is not published");
        }
        Line line = lineRepo.findById(lineId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Line not found"));
        if (!line.getVersion().getId().equals(versionId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Line not in version");
        }
        return lineStationRepo.findByLineIdWithStation(lineId).stream()
                .map(ls -> new LineStationResponse(ls.getId(), ls.getStation().getId(),
                        ls.getStation().getCanonicalName(), ls.getSequenceNo()))
                .toList();
    }
}