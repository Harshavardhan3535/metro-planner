package com.metro.metro_planner.service;

import com.metro.metro_planner.domain.*;
import com.metro.metro_planner.repository.*;
import com.metro.metro_planner.web.dto.VersionDto;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AdminVersionService {

    private final PlanVersionRepository versionRepo;
    private final LineRepository lineRepo;
    private final LineStationRepository lineStationRepo;
    private final StationRepository stationRepo;
    private final FareRuleRepository fareRepo;
    private final TravelTimeSettingRepository timeRepo;
    private final AuditLogService audit;
    private final MetroGraphCacheService graphCache;

    public AdminVersionService(PlanVersionRepository versionRepo,
                               LineRepository lineRepo,
                               LineStationRepository lineStationRepo,
                               StationRepository stationRepo,
                               FareRuleRepository fareRepo,
                               TravelTimeSettingRepository timeRepo,
                               AuditLogService audit,
                               MetroGraphCacheService graphCache) {
        this.versionRepo = versionRepo;
        this.lineRepo = lineRepo;
        this.lineStationRepo = lineStationRepo;
        this.stationRepo = stationRepo;
        this.fareRepo = fareRepo;
        this.timeRepo = timeRepo;
        this.audit = audit;
        this.graphCache = graphCache;
    }

    @Transactional
    public PlanVersion cloneVersion(Long sourceVersionId, String newLabel, Long adminUserId) {
    	// cloneVersion:
    	PlanVersion source = versionRepo.findByIdForUpdate(sourceVersionId)
    	        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Source version not found"));

    	// publish:
    	PlanVersion version = versionRepo.findByIdForUpdate(versionId)
    	        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Version not found"));
        if (newLabel == null || newLabel.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "newLabel is required");
        }
        if (versionRepo.existsByCityIdAndLabel(source.getCity().getId(), newLabel)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Label already exists for city");
        }

        PlanVersion clone = new PlanVersion(
                source.getCity(),
                newLabel,
                PlanVersion.Status.DRAFT,
                PlanVersion.Origin.SCENARIO,
                source.getSourceUrl(),
                source.getCapturedOn(),   // <-- copy, not LocalDate.now()
                "Cloned from " + source.getLabel()
        );
        PlanVersion savedClone = versionRepo.save(clone);

        // copy lines + line_stations
        List<Line> lines = lineRepo.findByVersionIdOrderByCodeAsc(source.getId());
        for (Line l : lines) {
            Line newLine = lineRepo.save(new Line(savedClone, l.getCode(), l.getName(), l.getLengthKm()));
            List<LineStation> stops = lineStationRepo.findByLineIdOrderBySequenceNoAsc(l.getId());
            for (LineStation ls : stops) {
                LineStation newLs = new LineStation(newLine, ls.getStation(), ls.getSequenceNo(), ls.getConfidence());
                newLs.setDistanceFromPreviousKm(ls.getDistanceFromPreviousKm());
                newLs.setDistanceBasis(ls.getDistanceBasis());
                lineStationRepo.save(newLs);
            }
        }

        // copy fare rules + travel time setting
        for (FareRule fr : fareRepo.findByVersionIdOrderByMinStopsAsc(source.getId())) {
            fareRepo.save(new FareRule(savedClone, fr.getMinStops(), fr.getMaxStops(), fr.getAmount(), fr.getNotes()));
        }
        timeRepo.findByVersionId(source.getId()).ifPresent(tts ->
                timeRepo.save(new TravelTimeSetting(savedClone,
                        tts.getMinutesPerStop(), tts.getMinutesPerTransfer())));

        audit.record(adminUserId, "CLONE_VERSION", "plan_version", savedClone.getId(),
                savedClone.getId(), "cloned from version " + source.getId() + " (" + source.getLabel() + ")");
        return savedClone;
    }

    @Transactional
    public PlanVersion publish(Long versionId, Long adminUserId) {
        PlanVersion version = versionRepo.findById(versionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Version not found"));
        if (version.getStatus() == PlanVersion.Status.PUBLISHED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Version is already PUBLISHED");
        }

        List<String> problems = validateForPublish(version);
        if (!problems.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot publish: " + String.join("; ", problems));
        }

        version.setStatus(PlanVersion.Status.PUBLISHED);
        version.setPublishedAt(Instant.now());
        PlanVersion saved = versionRepo.save(version);

        graphCache.evict(versionId);
        audit.record(adminUserId, "PUBLISH_VERSION", "plan_version", saved.getId(),
                saved.getId(), "published version " + saved.getLabel());
        return saved;
    }

    public void assertDraft(PlanVersion version) {
        if (version.getStatus() != PlanVersion.Status.DRAFT) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Version " + version.getLabel() + " is PUBLISHED and immutable");
        }
    }
    
    public VersionDto toDto(PlanVersion v) {
        return new VersionDto(
                v.getId(), v.getCity().getId(), v.getLabel(),
                v.getStatus().name(), v.getOrigin().name(),
                v.getSourceUrl(), v.getCapturedOn());
    }

    private List<String> validateForPublish(PlanVersion version) {
        List<String> problems = new ArrayList<>();
        List<Line> lines = lineRepo.findByVersionIdOrderByCodeAsc(version.getId());
        if (lines.isEmpty()) {
            problems.add("no lines in version");
            return problems;
        }
        for (Line l : lines) {
            List<LineStation> stops = lineStationRepo.findByLineIdOrderBySequenceNoAsc(l.getId());
            if (stops.size() < 2) {
                problems.add("line " + l.getCode() + " has fewer than 2 stations");
            }
            for (int i = 0; i < stops.size(); i++) {
                int expectedSeq = i + 1;
                if (stops.get(i).getSequenceNo() != expectedSeq) {
                    problems.add("line " + l.getCode() + " sequence not continuous at index " + i);
                    break;
                }
            }
        }
        return problems;
    }
}