package com.metro.metro_planner.web;

import com.metro.metro_planner.domain.AppUser;
import com.metro.metro_planner.repository.AppUserRepository;
import com.metro.metro_planner.service.AdminCrudService;
import com.metro.metro_planner.web.dto.*;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.metro.metro_planner.web.dto.StationDto;

import java.util.List;

@RestController
@RequestMapping("/api/admin/versions/{versionId}")
public class AdminCrudController {

    private final AdminCrudService svc;
    private final AppUserRepository userRepo;

    public AdminCrudController(AdminCrudService svc, AppUserRepository userRepo) {
        this.svc = svc;
        this.userRepo = userRepo;
    }

    private Long uid(Authentication auth) {
        return auth == null ? null
                : userRepo.findByEmail(auth.getName()).map(AppUser::getId).orElse(null);
    }

    @PostMapping("/stations")
    public StationResponse addStation(@PathVariable Long versionId,
                                      @Valid @RequestBody StationRequest req,
                                      Authentication auth) {
        return svc.addStation(versionId, req, uid(auth));
    }

    @PutMapping("/stations/{stationId}")
    public StationResponse renameStation(@PathVariable Long versionId,
                                         @PathVariable Long stationId,
                                         @Valid @RequestBody StationRequest req,
                                         Authentication auth) {
        return svc.renameStation(versionId, stationId, req, uid(auth));
    }

    @DeleteMapping("/stations/{stationId}")
    public void deleteStation(@PathVariable Long versionId,
                              @PathVariable Long stationId,
                              Authentication auth) {
        svc.deleteStation(versionId, stationId, uid(auth));
    }

    @PostMapping("/stations/{stationId}/aliases")
    public AliasResponse addAlias(@PathVariable Long versionId,
                                  @PathVariable Long stationId,
                                  @Valid @RequestBody AliasRequest req,
                                  Authentication auth) {
        return svc.addAlias(versionId, stationId, req, uid(auth));
    }

    @DeleteMapping("/stations/{stationId}/aliases/{aliasId}")
    public void deleteAlias(@PathVariable Long versionId,
                            @PathVariable Long stationId,
                            @PathVariable Long aliasId,
                            Authentication auth) {
        svc.deleteAlias(versionId, stationId, aliasId, uid(auth));
    }
    
    @GetMapping("/lines")
    public List<LineResponse> adminLines(@PathVariable Long versionId) {
        return svc.adminListLines(versionId);
    }

    @GetMapping("/lines/{lineId}/stations")
    public List<LineStationResponse> adminLineStations(@PathVariable Long versionId,
                                                       @PathVariable Long lineId) {
        return svc.adminListLineStations(versionId, lineId);
    }

    @PostMapping("/lines")
    public LineResponse createLine(@PathVariable Long versionId,
                                   @Valid @RequestBody LineRequest req,
                                   Authentication auth) {
        return svc.createLine(versionId, req, uid(auth));
    }

    @PutMapping("/lines/{lineId}")
    public LineResponse updateLine(@PathVariable Long versionId,
                                   @PathVariable Long lineId,
                                   @Valid @RequestBody LineRequest req,
                                   Authentication auth) {
        return svc.updateLine(versionId, lineId, req, uid(auth));
    }

    @DeleteMapping("/lines/{lineId}")
    public void deleteLine(@PathVariable Long versionId,
                           @PathVariable Long lineId,
                           Authentication auth) {
        svc.deleteLine(versionId, lineId, uid(auth));
    }

    @PutMapping("/lines/{lineId}/stations")
    public List<LineStationResponse> reorder(@PathVariable Long versionId,
                                             @PathVariable Long lineId,
                                             @Valid @RequestBody ReorderRequest req,
                                             Authentication auth) {
        return svc.reorderLineStations(versionId, lineId, req, uid(auth));
    }
    
    @GetMapping("/api/admin/cities/{cityId}/versions")
    public List<AdminVersionDto> adminVersionsForCity(@PathVariable Long cityId) {
        return svc.adminListVersionsForCity(cityId);
    }
    
    @GetMapping("/stations")
    public org.springframework.data.domain.Page<StationDto> adminStations(@PathVariable Long versionId,
                                                                          @RequestParam(defaultValue = "0") int page,
                                                                          @RequestParam(defaultValue = "100") int size) {
        return svc.adminStationsForVersion(versionId, page, size);
    }
}