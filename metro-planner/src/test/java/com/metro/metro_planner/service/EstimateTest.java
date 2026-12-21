package com.metro.metro_planner.service;

import com.metro.metro_planner.domain.*;
import com.metro.metro_planner.graph.*;
import com.metro.metro_planner.repository.*;
import com.metro.metro_planner.web.dto.RouteMode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.metro.metro_planner.web.dto.RouteResult;

class EstimateTest {

    private PlanVersion v;
    private Station s1;
    private Station s2;
    private City city;
    private MetroGraphCacheService cache;
    private FareRuleRepository fareRepo;
    private TravelTimeSettingRepository timeRepo;
    private RouteQueryService svc;
    private StationRepository stationRepo;
    private PlanVersionRepository versionRepo;

    private void setup() {
        city = mock(City.class);
        when(city.getId()).thenReturn(1L);
        v = mock(PlanVersion.class);
        when(v.getStatus()).thenReturn(PlanVersion.Status.PUBLISHED);
        when(v.getCity()).thenReturn(city);
        when(v.getId()).thenReturn(1L);

        s1 = mock(Station.class);
        when(s1.getId()).thenReturn(10L);
        when(s1.getCity()).thenReturn(city);
        s2 = mock(Station.class);
        when(s2.getId()).thenReturn(11L);
        when(s2.getCity()).thenReturn(city);

        versionRepo = mock(PlanVersionRepository.class);
        stationRepo = mock(StationRepository.class);
        cache = mock(MetroGraphCacheService.class);
        fareRepo = mock(FareRuleRepository.class);
        timeRepo = mock(TravelTimeSettingRepository.class);

        svc = new RouteQueryService(versionRepo, stationRepo, cache, fareRepo, timeRepo);

        when(versionRepo.findById(1L)).thenReturn(Optional.of(v));
        when(stationRepo.findById(10L)).thenReturn(Optional.of(s1));
        when(stationRepo.findById(11L)).thenReturn(Optional.of(s2));

        // 5-stop route via 2-line graph
        MetroGraph g = new MetroGraph();
        GraphNode a = new GraphNode("A", "I");
        GraphNode b = new GraphNode("B", "I");
        GraphNode c = new GraphNode("C", "I");
        GraphNode d = new GraphNode("D", "I");
        GraphNode e = new GraphNode("E", "I");
        g.addEdge(a, b, 1, 0);
        g.addEdge(b, c, 1, 0);
        g.addEdge(c, d, 1, 0);
        g.addEdge(d, e, 1, 0);
        CachedGraph cg = new CachedGraph(g, Map.of(
                10L, Set.of(a),
                11L, Set.of(e)));
        when(cache.getGraph(1L)).thenReturn(cg);

        // Fare slabs: 1-3 = 15, 4-8 = 25, 9+ = 35
        FareRule r1 = new FareRule(v, 1, 3, new BigDecimal("15"), "slab");
        FareRule r2 = new FareRule(v, 4, 8, new BigDecimal("25"), "slab");
        FareRule r3 = new FareRule(v, 9, 999, new BigDecimal("35"), "slab");
        when(fareRepo.findByVersionIdOrderByMinStopsAsc(1L)).thenReturn(List.of(r1, r2, r3));

        TravelTimeSetting tts = new TravelTimeSetting(v, 3, 5);
        when(timeRepo.findByVersionId(1L)).thenReturn(Optional.of(tts));
    }

    @Test
    void fareFor4StopsIs25() {
        setup();
        var res = svc.findRoute(1L, 10L, 11L, RouteMode.FEWEST_STOPS);
        assertEquals(4, res.totalStops());
        assertEquals("25.00", res.estimatedFare().value());
        assertEquals("INR", res.estimatedFare().currency());
        assertEquals("ASSUMED", res.estimatedFare().basis());
    }

    @Test
    void timeFor4StopsZeroTransfersIs12Minutes() {
        setup();
        var res = svc.findRoute(1L, 10L, 11L, RouteMode.FEWEST_STOPS);
        assertEquals(4 * 3, Integer.parseInt(res.estimatedTravelTime().value()));
    }

    @Test
    void stationIdFilledOnStops() {
        setup();
        var res = svc.findRoute(1L, 10L, 11L, RouteMode.FEWEST_STOPS);
        RouteResult.Leg leg = res.legs().get(0);
        assertEquals(10L, leg.stations().get(0).stationId());
        assertEquals(11L, leg.stations().get(leg.stations().size() - 1).stationId());
    }
}