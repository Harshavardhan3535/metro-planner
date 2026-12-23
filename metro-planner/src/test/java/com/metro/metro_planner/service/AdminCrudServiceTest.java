package com.metro.metro_planner.service;

import com.metro.metro_planner.domain.*;
import com.metro.metro_planner.repository.*;
import com.metro.metro_planner.web.dto.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AdminCrudServiceTest {

    private final PlanVersionRepository versionRepo = mock(PlanVersionRepository.class);
    private final StationRepository stationRepo = mock(StationRepository.class);
    private final StationAliasRepository aliasRepo = mock(StationAliasRepository.class);
    private final LineRepository lineRepo = mock(LineRepository.class);
    private final LineStationRepository lsRepo = mock(LineStationRepository.class);
    private final AdminVersionService guard = mock(AdminVersionService.class);
    private final AuditLogService audit = mock(AuditLogService.class);
    private final MetroGraphCacheService cache = mock(MetroGraphCacheService.class);

    private final AdminCrudService svc = new AdminCrudService(
            versionRepo, stationRepo, aliasRepo, lineRepo, lsRepo, guard, audit, cache);

    private PlanVersion draftVersion(Long id) {
        City city = mock(City.class);
        doReturn(1L).when(city).getId();
        PlanVersion v = mock(PlanVersion.class);
        doReturn(PlanVersion.Status.DRAFT).when(v).getStatus();
        doReturn(id).when(v).getId();
        doReturn(city).when(v).getCity();
        doReturn("v-draft").when(v).getLabel();
        return v;
    }

    private Station station(Long id, Long cityId) {
        Station s = mock(Station.class);
        doReturn(id).when(s).getId();
        doReturn("Station " + id).when(s).getCanonicalName();
        doReturn("station " + id).when(s).getNormalizedName();
        City city = mock(City.class);
        doReturn(cityId).when(city).getId();
        doReturn(city).when(s).getCity();
        return s;
    }

    @Test
    void addStation_onDraft_succeeds() {
        PlanVersion v = draftVersion(2L);
        when(versionRepo.findById(2L)).thenReturn(Optional.of(v));
        when(stationRepo.existsByCityIdAndNormalizedName(1L, "new station")).thenReturn(false);
        Station saved = station(50L, 1L);
        when(stationRepo.save(any(Station.class))).thenReturn(saved);

        StationResponse res = svc.addStation(2L, new StationRequest("New Station"), 99L);
        assertEquals(50L, res.id());
        verify(audit).record(eq(99L), eq("ADD_STATION"), eq("station"), eq(50L), eq(2L), anyString());
    }

    @Test
    void addStation_duplicateName_returns409() {
        PlanVersion v = draftVersion(2L);
        when(versionRepo.findById(2L)).thenReturn(Optional.of(v));
        when(stationRepo.existsByCityIdAndNormalizedName(1L, "new station")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> svc.addStation(2L, new StationRequest("New Station"), 99L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void deleteStation_whenUsedOnLine_returns409() {
        PlanVersion v = draftVersion(2L);
        when(versionRepo.findById(2L)).thenReturn(Optional.of(v));
        when(lsRepo.existsByStationId(10L)).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> svc.deleteStation(2L, 10L, 99L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void addAlias_whenAliasMatchesAnotherStation_returns409() {
        PlanVersion v = draftVersion(2L);
        Station target = station(10L, 1L);
        when(versionRepo.findById(2L)).thenReturn(Optional.of(v));
        when(stationRepo.findById(10L)).thenReturn(Optional.of(target));
        when(stationRepo.existsByCityIdAndNormalizedName(1L, "other station")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> svc.addAlias(2L, 10L, new AliasRequest("Other Station"), 99L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void reorder_withDuplicateStation_returns400() {
        PlanVersion v = draftVersion(2L);
        Line l = mock(Line.class);
        when(l.getVersion()).thenReturn(v);
        when(versionRepo.findById(2L)).thenReturn(Optional.of(v));
        when(lineRepo.findById(30L)).thenReturn(Optional.of(l));

        ReorderRequest req = new ReorderRequest(List.of(1L, 2L, 1L));
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> svc.reorderLineStations(2L, 30L, req, 99L));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void reorder_happyPath_persistsAndEvictsCache() {
        PlanVersion v = draftVersion(2L);
        Line l = mock(Line.class);
        when(l.getId()).thenReturn(30L);
        when(l.getCode()).thenReturn("X");
        when(l.getVersion()).thenReturn(v);
        when(versionRepo.findById(2L)).thenReturn(Optional.of(v));
        when(lineRepo.findById(30L)).thenReturn(Optional.of(l));

        Station s1 = station(1L, 1L);
        Station s2 = station(2L, 1L);
        when(stationRepo.findById(1L)).thenReturn(Optional.of(s1));
        when(stationRepo.findById(2L)).thenReturn(Optional.of(s2));

        when(lsRepo.save(any(LineStation.class))).thenAnswer(inv -> inv.getArgument(0));

        List<LineStationResponse> out = svc.reorderLineStations(2L, 30L,
                new ReorderRequest(List.of(1L, 2L)), 99L);
        assertEquals(2, out.size());
        assertEquals(1, out.get(0).sequenceNo());
        assertEquals(2, out.get(1).sequenceNo());
        verify(lsRepo).deleteByLineId(30L);
        verify(cache).evict(2L);
    }
    
    @Test
    void createLine_duplicateCode_returns409() {
        PlanVersion v = draftVersion(2L);
        when(versionRepo.findById(2L)).thenReturn(Optional.of(v));
        when(lineRepo.existsByVersionIdAndCode(2L, "I")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> svc.createLine(2L, new LineRequest("I", "Dup", null), 99L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void mutations_onPublishedVersion_throw409() {
        PlanVersion v = draftVersion(2L);
        doThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Version v1 is PUBLISHED and immutable"))
                .when(guard).assertDraft(v);
        when(versionRepo.findById(2L)).thenReturn(Optional.of(v));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> svc.addStation(2L, new StationRequest("X"), 99L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }
}