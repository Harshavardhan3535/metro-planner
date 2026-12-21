package com.metro.metro_planner.service;

import com.metro.metro_planner.domain.*;
import com.metro.metro_planner.graph.*;
import com.metro.metro_planner.repository.PlanVersionRepository;
import com.metro.metro_planner.repository.StationRepository;
import com.metro.metro_planner.web.dto.RouteMode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RouteQueryServiceTest {

    private final PlanVersionRepository versionRepo = mock(PlanVersionRepository.class);
    private final StationRepository stationRepo = mock(StationRepository.class);
    private final MetroGraphCacheService cache = mock(MetroGraphCacheService.class);
    private final RouteQueryService svc = new RouteQueryService(versionRepo, stationRepo, cache);

    private PlanVersion version(PlanVersion.Status status, long cityId) {
        City c = mock(City.class);
        when(c.getId()).thenReturn(cityId);
        PlanVersion v = mock(PlanVersion.class);
        when(v.getStatus()).thenReturn(status);
        when(v.getCity()).thenReturn(c);
        return v;
    }
    private Station station(long id, long cityId) {
        Station s = mock(Station.class);
        when(s.getId()).thenReturn(id);
        City c = mock(City.class);
        when(c.getId()).thenReturn(cityId);
        when(s.getCity()).thenReturn(c);
        return s;
    }

    @Test
    void draftVersion_returns403() {
        when(versionRepo.findById(1L)).thenReturn(Optional.of(version(PlanVersion.Status.DRAFT, 1L)));
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> svc.findRoute(1L, 10L, 11L, RouteMode.FEWEST_STOPS));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void stationFromDifferentCity_returns400() {
        when(versionRepo.findById(1L)).thenReturn(Optional.of(version(PlanVersion.Status.PUBLISHED, 1L)));
        when(stationRepo.findById(10L)).thenReturn(Optional.of(station(10L, 1L)));
        when(stationRepo.findById(11L)).thenReturn(Optional.of(station(11L, 2L))); // different city
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> svc.findRoute(1L, 10L, 11L, RouteMode.FEWEST_STOPS));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void unknownStation_returns404() {
        when(versionRepo.findById(1L)).thenReturn(Optional.of(version(PlanVersion.Status.PUBLISHED, 1L)));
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
        when(versionRepo.findById(1L)).thenReturn(Optional.of(version(PlanVersion.Status.PUBLISHED, 1L)));
        when(stationRepo.findById(10L)).thenReturn(Optional.of(station(10L, 1L)));
        MetroGraph g = new MetroGraph();
        GraphNode a1 = new GraphNode("Station A", "I");
        g.addEdge(a1, new GraphNode("Station B", "I"), 1, 0);
        CachedGraph cg = new CachedGraph(g, Map.of(10L, Set.of(a1)));
        when(cache.getGraph(1L)).thenReturn(cg);

        var res = svc.findRoute(1L, 10L, 10L, RouteMode.FEWEST_STOPS);
        assertEquals(1, res.legs().size());
        assertEquals(1, res.legs().get(0).stations().size());
        assertEquals("Station A", res.legs().get(0).stations().get(0).stationName());
        assertEquals(0, res.totalStops());
        assertEquals(0, res.totalTransfers());
    }
}