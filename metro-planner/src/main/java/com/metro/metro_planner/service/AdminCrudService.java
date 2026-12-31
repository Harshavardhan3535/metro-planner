package com.metro.metro_planner.service;

import com.metro.metro_planner.domain.*;
import com.metro.metro_planner.repository.*;
import com.metro.metro_planner.web.dto.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class AdminCrudService {

    private final PlanVersionRepository versionRepo;
    private final StationRepository stationRepo;
    private final StationAliasRepository aliasRepo;
    private final LineRepository lineRepo;
    private final LineStationRepository lineStationRepo;
    private final AdminVersionService versionGuard;
    private final AuditLogService audit;
    private final MetroGraphCacheService graphCache;

    public AdminCrudService(PlanVersionRepository versionRepo,
                            StationRepository stationRepo,
                            StationAliasRepository aliasRepo,
                            LineRepository lineRepo,
                            LineStationRepository lineStationRepo,
                            AdminVersionService versionGuard,
                            AuditLogService audit,
                            MetroGraphCacheService graphCache) {
        this.versionRepo = versionRepo;
        this.stationRepo = stationRepo;
        this.aliasRepo = aliasRepo;
        this.lineRepo = lineRepo;
        this.lineStationRepo = lineStationRepo;
        this.versionGuard = versionGuard;
        this.audit = audit;
        this.graphCache = graphCache;
    }
    
    public List<LineResponse> adminListLines(Long versionId) {
        if (!versionRepo.existsById(versionId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Version not found");
        }
        return lineRepo.findByVersionIdOrderByCodeAsc(versionId).stream()
                .map(l -> new LineResponse(l.getId(), l.getCode(), l.getName(), l.getLengthKm(), versionId))
                .toList();
    }

    public List<LineStationResponse> adminListLineStations(Long versionId, Long lineId) {
        Line l = lineRepo.findById(lineId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Line not found"));
        if (!l.getVersion().getId().equals(versionId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Line belongs to another version");
        }
        return lineStationRepo.findByLineIdWithStation(lineId).stream()
                .map(ls -> new LineStationResponse(ls.getId(), ls.getStation().getId(),
                        ls.getStation().getCanonicalName(), ls.getSequenceNo()))
                .toList();
    }

    private PlanVersion requireDraftVersion(Long versionId) {
        PlanVersion v = versionRepo.findByIdForUpdate(versionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Version not found"));
        versionGuard.assertDraft(v);
        return v;
    }
    
    /** Returns the station only if it belongs to the version's city and is not used by any PUBLISHED version. */
    private Station requireMutableStation(PlanVersion v, Long stationId) {
        Station s = stationRepo.findById(stationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Station not found"));
        if (!s.getCity().getId().equals(v.getCity().getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Station does not belong to this version's city");
        }
        // Block mutation if any PUBLISHED version uses this station (via line_station -> line -> version)
        boolean usedByPublished = lineStationRepo.findByStationId(stationId).stream()
                .map(ls -> ls.getLine().getVersion().getStatus())
                .anyMatch(st -> st == PlanVersion.Status.PUBLISHED);
        if (usedByPublished) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Station is used by a PUBLISHED version and cannot be modified; clone instead");
        }
        return s;
    }

    private String normalize(String name) {
        return name.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    // ---------- Stations ----------

    @Transactional
    public StationResponse addStation(Long versionId, StationRequest req, Long userId) {
        PlanVersion v = requireDraftVersion(versionId);
        Long cityId = v.getCity().getId();
        String norm = normalize(req.canonicalName());
        if (stationRepo.existsByCityIdAndNormalizedName(cityId, norm)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Station already exists in city");
        }
        Station s = stationRepo.save(new Station(v.getCity(), req.canonicalName().trim(), norm));
        audit.record(userId, "ADD_STATION", "station", s.getId(), versionId,
                "added station " + s.getCanonicalName());
        return new StationResponse(s.getId(), s.getCanonicalName(), s.getNormalizedName(), cityId);
    }

    @Transactional
    public StationResponse renameStation(Long versionId, Long stationId, StationRequest req, Long userId) {
        PlanVersion v = requireDraftVersion(versionId);
        Station s = requireMutableStation(v, stationId);
        String norm = normalize(req.canonicalName());
        if (!s.getNormalizedName().equals(norm)
                && stationRepo.existsByCityIdAndNormalizedName(v.getCity().getId(), norm)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Another station already uses that name");
        }
        String old = s.getCanonicalName();
        s.setCanonicalName(req.canonicalName().trim());
        s.setNormalizedName(norm);
        stationRepo.save(s);
        audit.record(userId, "RENAME_STATION", "station", s.getId(), versionId,
                "renamed '" + old + "' -> '" + s.getCanonicalName() + "'");
        graphCache.evict(versionId);
        return new StationResponse(s.getId(), s.getCanonicalName(), s.getNormalizedName(),
                v.getCity().getId());
    }

    @Transactional
    public void deleteStation(Long versionId, Long stationId, Long userId) {
        PlanVersion v = requireDraftVersion(versionId);   // <-- capture it
        if (lineStationRepo.existsByStationId(stationId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Station is used on one or more lines; remove line_stations first");
        }
        Station s = requireMutableStation(v, stationId);
        String name = s.getCanonicalName();
        stationRepo.delete(s);
        audit.record(userId, "DELETE_STATION", "station", stationId, versionId, "deleted '" + name + "'");
        graphCache.evict(versionId);
    }

    // ---------- Aliases ----------

    @Transactional
    public AliasResponse addAlias(Long versionId, Long stationId, AliasRequest req, Long userId) {
        PlanVersion v = requireDraftVersion(versionId);
        Station s = requireMutableStation(v, stationId);
        String alias = req.aliasName().trim();
        String norm = normalize(alias);
        if (stationRepo.existsByCityIdAndNormalizedName(v.getCity().getId(), norm)
                && !norm.equals(s.getNormalizedName())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Alias matches another station's name");
        }
        if (aliasRepo.existsByStationIdAndAliasName(stationId, alias)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Alias already exists for station");
        }
        StationAlias saved = aliasRepo.save(new StationAlias(s, alias));
        audit.record(userId, "ADD_ALIAS", "station_alias", saved.getId(), versionId,
                "alias '" + alias + "' for station " + s.getCanonicalName());
        return new AliasResponse(saved.getId(), stationId, alias);
    }

    @Transactional
    public void deleteAlias(Long versionId, Long stationId, Long aliasId, Long userId) {
        requireDraftVersion(versionId);
        StationAlias a = aliasRepo.findById(aliasId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Alias not found"));
        if (!a.getStation().getId().equals(stationId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Alias does not belong to station");
        }
        String alias = a.getAliasName();
        aliasRepo.delete(a);
        audit.record(userId, "DELETE_ALIAS", "station_alias", aliasId, versionId, "deleted alias '" + alias + "'");
    }

    // ---------- Lines ----------

    @Transactional
    public LineResponse createLine(Long versionId, LineRequest req, Long userId) {
        PlanVersion v = requireDraftVersion(versionId);
        String code = req.code().trim();
        if (lineRepo.existsByVersionIdAndCode(versionId, code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Line code already exists in version");
        }
        Line l = lineRepo.save(new Line(v, code, req.name().trim(), req.lengthKm()));
        audit.record(userId, "ADD_LINE", "line", l.getId(), versionId,
                "added line " + l.getCode() + " '" + l.getName() + "'");
        graphCache.evict(versionId);
        return new LineResponse(l.getId(), l.getCode(), l.getName(), l.getLengthKm(), versionId);
    }

    @Transactional
    public LineResponse updateLine(Long versionId, Long lineId, LineRequest req, Long userId) {
        requireDraftVersion(versionId);
        Line l = lineRepo.findById(lineId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Line not found"));
        if (!l.getVersion().getId().equals(versionId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Line belongs to another version");
        }
        l.setName(req.name().trim());
        l.setLengthKm(req.lengthKm());
        lineRepo.save(l);
        audit.record(userId, "UPDATE_LINE", "line", l.getId(), versionId,
                "updated line " + l.getCode());
        graphCache.evict(versionId);
        return new LineResponse(l.getId(), l.getCode(), l.getName(), l.getLengthKm(), versionId);
    }

    @Transactional
    public void deleteLine(Long versionId, Long lineId, Long userId) {
        requireDraftVersion(versionId);
        Line l = lineRepo.findById(lineId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Line not found"));
        if (!l.getVersion().getId().equals(versionId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Line belongs to another version");
        }
        String code = l.getCode();
        lineStationRepo.deleteByLineIdBulk(lineId);
        lineRepo.delete(l);
        audit.record(userId, "DELETE_LINE", "line", lineId, versionId, "deleted line " + code);
        graphCache.evict(versionId);
    }

    // ---------- Reorder line_stations ----------
    @Transactional
    public List<LineStationResponse> reorderLineStations(Long versionId, Long lineId,
                                                         ReorderRequest req, Long userId) {
        PlanVersion v = requireDraftVersion(versionId);
        Line l = lineRepo.findById(lineId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Line not found"));
        if (!l.getVersion().getId().equals(versionId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Line belongs to another version");
        }
        List<Long> ids = req.stationIds();
        if (ids == null || ids.size() < 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A line needs at least 2 stations");
        }
        Set<Long> seen = new HashSet<>();
        for (Long sid : ids) {
            if (!seen.add(sid)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Duplicate station in reorder list: " + sid);
            }
            Station s = stationRepo.findById(sid)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Unknown station: " + sid));
            if (!s.getCity().getId().equals(v.getCity().getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Station " + sid + " belongs to a different city");
            }
        }

        // Snapshot old rows keyed by stationId to preserve confidence + distance fields
        // Build old predecessor map: stationId -> previous stationId (or null for first)
        Map<Long, Long> oldPrevByStation = new HashMap<>();
        List<LineStation> oldOrdered = lineStationRepo.findByLineIdOrderBySequenceNoAsc(lineId);
        for (int i = 0; i < oldOrdered.size(); i++) {
            Long sid = oldOrdered.get(i).getStation().getId();
            Long prev = i == 0 ? null : oldOrdered.get(i - 1).getStation().getId();
            oldPrevByStation.put(sid, prev);
        }
        // Also snapshot oldByStation rows for confidence
        Map<Long, LineStation> oldByStation = new HashMap<>();
        for (LineStation ls : oldOrdered) {
            oldByStation.put(ls.getStation().getId(), ls);
        }

        lineStationRepo.deleteByLineIdBulk(lineId);
        lineStationRepo.flush();

        List<LineStation> saved = new ArrayList<>();
        int seq = 1;
        Long previousNewId = null;
        for (Long sid : ids) {
            Station s = stationRepo.findById(sid).orElseThrow();
            LineStation old = oldByStation.get(sid);
            LineStation.Confidence conf = old != null ? old.getConfidence() : LineStation.Confidence.MEDIUM;
            LineStation ls = new LineStation(l, s, seq++, conf);

            // Keep distance only if predecessor is unchanged
            Long oldPrev = oldPrevByStation.get(sid);
            boolean samePredecessor = (oldPrev == null && previousNewId == null)
                    || (oldPrev != null && oldPrev.equals(previousNewId));
            if (old != null && samePredecessor) {
                ls.setDistanceFromPreviousKm(old.getDistanceFromPreviousKm());
                ls.setDistanceBasis(old.getDistanceBasis());
            } else {
                ls.setDistanceFromPreviousKm(null);
                ls.setDistanceBasis(LineStation.DistanceBasis.UNKNOWN);
            }

            saved.add(lineStationRepo.save(ls));
            previousNewId = sid;
        }

        audit.record(userId, "REORDER_LINE_STATIONS", "line", lineId, versionId,
                "reordered line " + l.getCode() + " to " + ids.size() + " stations");
        graphCache.evict(versionId);

        return saved.stream()
                .map(ls -> new LineStationResponse(ls.getId(), ls.getStation().getId(),
                        ls.getStation().getCanonicalName(), ls.getSequenceNo()))
                .toList();
    }
    
 // --- Admin read endpoints (all statuses allowed for admin) ---

    public List<AdminVersionDto> adminListVersionsForCity(Long cityId) {
        return versionRepo.findByCityId(cityId).stream()
                .map(v -> new AdminVersionDto(
                        v.getId(), v.getCity().getId(), v.getLabel(),
                        v.getStatus().name(), v.getOrigin().name(),
                        v.getSourceUrl(), v.getCapturedOn(), v.getPublishedAt(), v.getNotes()))
                .toList();
    }

    public org.springframework.data.domain.Page<StationDto> adminStationsForVersion(Long versionId, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        var pageable = org.springframework.data.domain.PageRequest.of(
                Math.max(page, 0), safeSize,
                org.springframework.data.domain.Sort.by("canonicalName").ascending());
        return stationRepo.searchByVersionNoFilter(versionId, pageable)
                .map(s -> new StationDto(s.getId(), s.getCanonicalName(), s.getNormalizedName()));
    }
}