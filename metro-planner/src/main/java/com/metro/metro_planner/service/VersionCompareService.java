package com.metro.metro_planner.service;

import com.metro.metro_planner.domain.Line;
import com.metro.metro_planner.domain.LineStation;
import com.metro.metro_planner.domain.PlanVersion;
import com.metro.metro_planner.repository.LineRepository;
import com.metro.metro_planner.repository.LineStationRepository;
import com.metro.metro_planner.repository.PlanVersionRepository;
import com.metro.metro_planner.web.dto.VersionCompareDto;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class VersionCompareService {

    private record Stop(String lineCode, Long stationId, String canonicalName,
                        String normalizedName, int seq) {}

    private final PlanVersionRepository versionRepo;
    private final LineRepository lineRepo;
    private final LineStationRepository lineStationRepo;

    public VersionCompareService(PlanVersionRepository versionRepo,
                                 LineRepository lineRepo,
                                 LineStationRepository lineStationRepo) {
        this.versionRepo = versionRepo;
        this.lineRepo = lineRepo;
        this.lineStationRepo = lineStationRepo;
    }

    @Transactional(readOnly = true)
    public VersionCompareDto compare(Long baseId, Long targetId) {
        PlanVersion base = versionRepo.findById(baseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Base version not found"));
        PlanVersion target = versionRepo.findById(targetId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Target version not found"));

        if (!base.getCity().getId().equals(target.getCity().getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot compare versions from different cities");
        }
        
        if (base.getStatus() != PlanVersion.Status.PUBLISHED
                || target.getStatus() != PlanVersion.Status.PUBLISHED) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only PUBLISHED versions can be compared publicly");
        }

        Map<String, Line> baseLinesByCode = lineRepo.findByVersionIdOrderByCodeAsc(baseId)
                .stream().collect(Collectors.toMap(Line::getCode, l -> l, (a, b) -> a, LinkedHashMap::new));
        Map<String, Line> targetLinesByCode = lineRepo.findByVersionIdOrderByCodeAsc(targetId)
                .stream().collect(Collectors.toMap(Line::getCode, l -> l, (a, b) -> a, LinkedHashMap::new));

        List<VersionCompareDto.LineChange> linesAdded = new ArrayList<>();
        List<VersionCompareDto.LineChange> linesRemoved = new ArrayList<>();
        List<VersionCompareDto.LineChange> linesModified = new ArrayList<>();

        for (var e : targetLinesByCode.entrySet()) {
            Line t = e.getValue();
            Line b = baseLinesByCode.get(e.getKey());
            if (b == null) {
                linesAdded.add(toLineChange(t));
            } else {
                boolean nameDiff = !Objects.equals(b.getName(), t.getName());
                boolean lengthDiff;
                if (b.getLengthKm() == null && t.getLengthKm() == null) lengthDiff = false;
                else if (b.getLengthKm() == null || t.getLengthKm() == null) lengthDiff = true;
                else lengthDiff = b.getLengthKm().compareTo(t.getLengthKm()) != 0;
                if (nameDiff || lengthDiff) {
                    linesModified.add(toLineChange(t));
                }
            }
        }
        for (var e : baseLinesByCode.entrySet()) {
            if (!targetLinesByCode.containsKey(e.getKey())) {
                linesRemoved.add(toLineChange(e.getValue()));
            }
        }

        List<Stop> baseStops = collectStops(baseLinesByCode);
        List<Stop> targetStops = collectStops(targetLinesByCode);

        Set<String> baseStationNorms = baseStops.stream().map(Stop::normalizedName).collect(Collectors.toSet());
        Set<String> targetStationNorms = targetStops.stream().map(Stop::normalizedName).collect(Collectors.toSet());

        List<VersionCompareDto.StationChange> stationsAdded = new ArrayList<>();
        List<VersionCompareDto.StationChange> stationsRemoved = new ArrayList<>();

        Map<String, Stop> sampleByNormBase = new HashMap<>();
        for (Stop s : baseStops) sampleByNormBase.putIfAbsent(s.normalizedName(), s);
        Map<String, Stop> sampleByNormTarget = new HashMap<>();
        for (Stop s : targetStops) sampleByNormTarget.putIfAbsent(s.normalizedName(), s);

        for (String norm : targetStationNorms) {
            if (!baseStationNorms.contains(norm)) {
                Stop s = sampleByNormTarget.get(norm);
                List<String> lines = targetStops.stream()
                        .filter(x -> x.normalizedName().equals(norm))
                        .map(Stop::lineCode).distinct().sorted().toList();
                stationsAdded.add(new VersionCompareDto.StationChange(
                        s.stationId(), s.canonicalName(), s.normalizedName(), lines));
            }
        }
        for (String norm : baseStationNorms) {
            if (!targetStationNorms.contains(norm)) {
                Stop s = sampleByNormBase.get(norm);
                List<String> lines = baseStops.stream()
                        .filter(x -> x.normalizedName().equals(norm))
                        .map(Stop::lineCode).distinct().sorted().toList();
                stationsRemoved.add(new VersionCompareDto.StationChange(
                        s.stationId(), s.canonicalName(), s.normalizedName(), lines));
            }
        }

        Map<String, Stop> baseByLineNorm = new HashMap<>();
        for (Stop s : baseStops) baseByLineNorm.put(s.lineCode() + "|" + s.normalizedName(), s);
        Map<String, Stop> targetByLineNorm = new HashMap<>();
        for (Stop s : targetStops) targetByLineNorm.put(s.lineCode() + "|" + s.normalizedName(), s);

        List<VersionCompareDto.StationMove> stationsMoved = new ArrayList<>();
        for (var e : targetByLineNorm.entrySet()) {
            Stop b = baseByLineNorm.get(e.getKey());
            Stop t = e.getValue();
            if (b != null && b.seq() != t.seq()) {
                stationsMoved.add(new VersionCompareDto.StationMove(
                        t.stationId(), t.canonicalName(), t.lineCode(),
                        b.seq(), t.seq()));
            }
        }

        linesAdded.sort(Comparator.comparing(VersionCompareDto.LineChange::code));
        linesRemoved.sort(Comparator.comparing(VersionCompareDto.LineChange::code));
        linesModified.sort(Comparator.comparing(VersionCompareDto.LineChange::code));
        stationsAdded.sort(Comparator.comparing(VersionCompareDto.StationChange::normalizedName));
        stationsRemoved.sort(Comparator.comparing(VersionCompareDto.StationChange::normalizedName));
        stationsMoved.sort(Comparator.comparing(VersionCompareDto.StationMove::lineCode)
                .thenComparing(VersionCompareDto.StationMove::targetSequence));

        return new VersionCompareDto(
                new VersionCompareDto.VersionRef(base.getId(), base.getLabel(),
                        base.getOrigin().name(), base.getStatus().name()),
                new VersionCompareDto.VersionRef(target.getId(), target.getLabel(),
                        target.getOrigin().name(), target.getStatus().name()),
                linesAdded, linesRemoved, linesModified,
                stationsAdded, stationsRemoved, stationsMoved);
    }

    private VersionCompareDto.LineChange toLineChange(Line l) {
        return new VersionCompareDto.LineChange(l.getId(), l.getCode(), l.getName(), l.getLengthKm());
    }

    private List<Stop> collectStops(Map<String, Line> linesByCode) {
        List<Stop> out = new ArrayList<>();
        for (Line l : linesByCode.values()) {
            List<LineStation> stops = lineStationRepo.findByLineIdOrderBySequenceNoAsc(l.getId());
            for (LineStation ls : stops) {
                out.add(new Stop(l.getCode(), ls.getStation().getId(),
                        ls.getStation().getCanonicalName(), ls.getStation().getNormalizedName(),
                        ls.getSequenceNo()));
            }
        }
        return out;
    }
}