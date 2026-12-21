package com.metro.metro_planner.service;

import com.metro.metro_planner.domain.*;
import com.metro.metro_planner.graph.*;
import com.metro.metro_planner.repository.PlanVersionRepository;
import com.metro.metro_planner.repository.StationRepository;
import com.metro.metro_planner.web.dto.RouteMode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.metro.metro_planner.repository.FareRuleRepository;
import com.metro.metro_planner.repository.TravelTimeSettingRepository;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class RouteQueryServiceTest {

    private final PlanVersionRepository versionRepo = mock(PlanVersionRepository.class);
    private final StationRepository stationRepo = mock(StationRepository.class);
    private final MetroGraphCacheService cache = mock(MetroGraphCacheService.class);
    private final FareRuleRepository fareRepo = mock(FareRuleRepository.class);
    private final TravelTimeSettingRepository timeRepo = mock(TravelTimeSettingRepository.class);
    private final RouteQueryService svc = new RouteQueryService(versionRepo, stationRepo, cache, fareRepo, timeRepo);

    private PlanVersion version(PlanVersion.Status status, long cityId) {
        City c = mock(City.class);
        doReturn(cityId).when(c).getId();
        PlanVersion v = mock(PlanVersion.class);
        doReturn(status).when(v).getStatus();
        doReturn(c).when(v).getCity();
        return v;
    }

    private Station station(long id, long cityId) {
        Station s = mock(Station.class);
        doReturn(id).when(s).getId();
        City c = mock(City.class);
        doReturn(cityId).when(c).getId();
        doReturn(c).when(s).getCity();
        return s;
    }

    @Test
    void draftVersion_returns403() {
        PlanVersion v = version(PlanVersion.Status.DRAFT, 1L);
        when(versionRepo.findById(1L)).thenReturn(Optional.of(v));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> svc.findRoute(1L, 10L, 11L, RouteMode.FEWEST_STOPS));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void stationFromDifferentCity_returns400() {
        PlanVersion v = version(PlanVersion.Status.PUBLISHED, 1L);
        Station from = station(10L, 1L);
        Station to = station(11L, 2L);
        when(versionRepo.findById(1L)).thenReturn(Optional.of(v));
        when(stationRepo.findById(10L)).thenReturn(Optional.of(from));
        when(stationRepo.findById(11L)).thenReturn(Optional.of(to));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> svc.findRoute(1L, 10L, 11L, RouteMode.FEWEST_STOPS));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void unknownStation_returns404() {
        PlanVersion v = version(PlanVersion.Status.PUBLISHED, 1L);
        when(versionRepo.findById(1L)).thenReturn(Optional.of(v));
        when(stationRepo.findById(10L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> svc.findRoute(1L, 10L, 11L, RouteMode.FEWEST_STOPS));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void unknownVersion_returns404() {
        when(versionRepo.findById(999L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> svc.findRoute(999L, 10L, 11L, RouteMode.FEWEST_STOPS));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void sameStation_returnsSingleStopResult() {
        PlanVersion v = version(PlanVersion.Status.PUBLISHED, 1L);
        Station s = station(10L, 1L);
        when(versionRepo.findById(1L)).thenReturn(Optional.of(v));
        when(stationRepo.findById(10L)).thenReturn(Optional.of(s));

        MetroGraph g = new MetroGraph();
        GraphNode a1 = new GraphNode("Station A", "I");
        g.addEdge(a1, new GraphNode("Station B", "I"), 1, 0);
        CachedGraph cg = new CachedGraph(g, Map.of(10L, Set.of(a1)));
        when(cache.getGraph(anyLong())).thenReturn(cg);

        // NEW — prevent NPE inside estimateFare/estimateTime when no settings exist
        when(fareRepo.findByVersionIdOrderByMinStopsAsc(anyLong())).thenReturn(java.util.List.of());
        when(timeRepo.findByVersionId(anyLong())).thenReturn(java.util.Optional.empty());

        var res = svc.findRoute(1L, 10L, 10L, RouteMode.FEWEST_STOPS);
        assertEquals(1, res.legs().size());
        assertEquals(1, res.legs().get(0).stations().size());
        assertEquals("Station A", res.legs().get(0).stations().get(0).stationName());
        assertEquals(0, res.totalStops());
        assertEquals(0, res.totalTransfers());
    }
}