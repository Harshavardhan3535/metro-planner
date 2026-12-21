//package com.metro.metro_planner.service;
//
//import com.metro.metro_planner.domain.*;
//import com.metro.metro_planner.graph.*;
//import com.metro.metro_planner.repository.*;
//import com.metro.metro_planner.web.dto.RouteResult;
//import org.springframework.http.HttpStatus;
//import org.springframework.stereotype.Service;
//import org.springframework.web.server.ResponseStatusException;
//
//import java.math.BigDecimal;
//import java.util.*;
//import java.util.stream.Collectors;
//
//@Service
//public class RouteQueryService {
//
//    private final PlanVersionRepository versionRepo;
//    private final StationRepository stationRepo;
//    private final LineRepository lineRepo;
//    private final LineStationRepository lineStationRepo;
//    private final RouteFinder finder = new RouteFinder();
//
//    public RouteQueryService(PlanVersionRepository versionRepo,
//                             StationRepository stationRepo,
//                             LineRepository lineRepo,
//                             LineStationRepository lineStationRepo) {
//        this.versionRepo = versionRepo;
//        this.stationRepo = stationRepo;
//        this.lineRepo = lineRepo;
//        this.lineStationRepo = lineStationRepo;
//    }
//
//    public RouteResult findRoute(Long versionId, Long fromStationId, Long toStationId, String mode) {
//    	PlanVersion version = versionRepo.findById(versionId)
//    	        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Version not found"));
//    	if (version.getStatus() != PlanVersion.Status.PUBLISHED) {
//    	    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Version is not published");
//    	}
//
//    	Station from = stationRepo.findById(fromStationId)
//    	        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "From station not found"));
//    	Station to = stationRepo.findById(toStationId)
//    	        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "To station not found"));
//
//    	if (!from.getCity().getId().equals(version.getCity().getId())
//    	        || !to.getCity().getId().equals(version.getCity().getId())) {
//    	    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
//    	            "Station does not belong to this version's city");
//    	}
//    	
//        MetroGraph graph = buildGraph(versionId);
//        Set<GraphNode> starts = stationNodesInVersion(graph, fromStationId);
//        Set<GraphNode> ends   = stationNodesInVersion(graph, toStationId);
//        if (starts.isEmpty() || ends.isEmpty()) {
//            return emptyResult(mode, from, to);
//        }
//
//        List<GraphNode> path;
//        if ("FEWEST_TRANSFERS".equalsIgnoreCase(mode)) {
//            path = finder.findFewestTransfers(graph, starts, ends);
//        } else {
//            path = finder.findFewestStops(graph, starts, ends);
//        }
//        if (path.isEmpty()) return emptyResult(mode, from, to);
//
//        return toResult(mode, path);
//    }
//
//    private MetroGraph buildGraph(Long versionId) {
//        List<Line> lines = lineRepo.findByVersionIdOrderByCodeAsc(versionId);
//        MetroGraph g = new MetroGraph();
//        Map<Long, String> lineCodeById = new HashMap<>();
//        for (Line l : lines) lineCodeById.put(l.getId(), l.getCode());
//
//        Map<GraphNode, GraphNode> stationLineNodes = new HashMap<>();
//        for (Line l : lines) {
//            List<LineStation> stops = lineStationRepo.findByLineIdOrderBySequenceNoAsc(l.getId());
//            for (int i = 0; i < stops.size() - 1; i++) {
//                LineStation a = stops.get(i), b = stops.get(i + 1);
//                GraphNode na = new GraphNode(a.getStation().getCanonicalName(), l.getCode());
//                GraphNode nb = new GraphNode(b.getStation().getCanonicalName(), l.getCode());
//                g.addEdge(na, nb, 1, 0);
//            }
//        }
//        // Transfer edges: same physical station, different line
//        for (Line l1 : lines) {
//            for (Line l2 : lines) {
//                if (l1.getId() >= l2.getId()) continue;
//                Set<Long> s1 = lineStationRepo.findByLineIdOrderBySequenceNoAsc(l1.getId())
//                        .stream().map(ls -> ls.getStation().getId()).collect(Collectors.toSet());
//                Set<Long> s2 = lineStationRepo.findByLineIdOrderBySequenceNoAsc(l2.getId())
//                        .stream().map(ls -> ls.getStation().getId()).collect(Collectors.toSet());
//                Set<Long> shared = new HashSet<>(s1);
//                shared.retainAll(s2);
//                for (Long sid : shared) {
//                    Station s = stationRepo.findById(sid).orElseThrow();
//                    g.addEdge(new GraphNode(s.getCanonicalName(), l1.getCode()),
//                              new GraphNode(s.getCanonicalName(), l2.getCode()), 0, 1);
//                }
//            }
//        }
//        return g;
//    }
//
//    private Set<GraphNode> stationNodesInVersion(MetroGraph graph, Long stationId) {
//        // find all GraphNodes in graph whose station name matches station id's canonical name
//        Station s = stationRepo.findById(stationId).orElse(null);
//        if (s == null) return Set.of();
//        Set<GraphNode> result = new HashSet<>();
//        for (GraphNode n : graph.nodes()) {
//            if (n.stationName().equals(s.getCanonicalName())) result.add(n);
//        }
//        return result;
//    }
//
//    private RouteResult toResult(String mode, List<GraphNode> path) {
//        // Build legs: group consecutive nodes by lineCode
//        List<RouteResult.Leg> legs = new ArrayList<>();
//        List<String> transferPoints = new ArrayList<>();
//        int totalStops = 0, totalTransfers = 0;
//
//        List<RouteResult.Stop> currentLeg = new ArrayList<>();
//        String currentLine = null;
//        for (int i = 0; i < path.size(); i++) {
//            GraphNode n = path.get(i);
//            if (currentLine == null) {
//                currentLine = n.lineCode();
//                currentLeg.add(new RouteResult.Stop(null, n.stationName(), i + 1));
//            } else if (n.lineCode().equals(currentLine)) {
//                currentLeg.add(new RouteResult.Stop(null, n.stationName(), i + 1));
//                if (i > 0) totalStops++;
//            } else {
//                // transfer point at previous node
//                transferPoints.add(path.get(i - 1).stationName());
//                legs.add(new RouteResult.Leg(currentLine, currentLeg));
//                currentLine = n.lineCode();
//                currentLeg = new ArrayList<>();
//                currentLeg.add(new RouteResult.Stop(null, n.stationName(), i + 1));
//                totalTransfers++;
//            }
//        }
//        if (!currentLeg.isEmpty()) legs.add(new RouteResult.Leg(currentLine, currentLeg));
//
//        return new RouteResult(
//                mode,
//                legs,
//                transferPoints,
//                totalStops,
//                totalTransfers,
//                new RouteResult.Estimated("ASSUMED", "INR", "ASSUMED", "estimated fare — assumption"),
//                new RouteResult.Estimated("ASSUMED", "MIN", "ASSUMED", "estimated travel time — assumption")
//        );
//    }
//
//    private RouteResult emptyResult(String mode, Station from, Station to) {
//        return new RouteResult(mode, List.of(), List.of(), 0, 0, null, null);
//    }
//}


package com.metro.metro_planner.service;

import com.metro.metro_planner.domain.*;
import com.metro.metro_planner.graph.*;
import com.metro.metro_planner.repository.*;
import com.metro.metro_planner.web.dto.RouteMode;
import com.metro.metro_planner.web.dto.RouteResult;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.*;

@Service
public class RouteQueryService {

    private final PlanVersionRepository versionRepo;
    private final StationRepository stationRepo;
    private final MetroGraphCacheService graphCache;
    private final FareRuleRepository fareRepo;
    private final TravelTimeSettingRepository timeRepo;
    private final RouteFinder finder = new RouteFinder();

    public RouteQueryService(PlanVersionRepository versionRepo,
                             StationRepository stationRepo,
                             MetroGraphCacheService graphCache,
                             FareRuleRepository fareRepo,
                             TravelTimeSettingRepository timeRepo) {
        this.versionRepo = versionRepo;
        this.stationRepo = stationRepo;
        this.graphCache = graphCache;
        this.fareRepo = fareRepo;
        this.timeRepo = timeRepo;
    }

    @Transactional(readOnly = true)
    public RouteResult findRoute(Long versionId, Long fromStationId, Long toStationId, RouteMode mode) {
        PlanVersion version = versionRepo.findById(versionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Version not found"));
        if (version.getStatus() != PlanVersion.Status.PUBLISHED) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Version is not published");
        }
        Station from = stationRepo.findById(fromStationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "From station not found"));
        Station to = stationRepo.findById(toStationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "To station not found"));
        if (!from.getCity().getId().equals(version.getCity().getId())
                || !to.getCity().getId().equals(version.getCity().getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Station does not belong to this version's city");
        }

        CachedGraph cg = graphCache.getGraph(versionId);
        Set<GraphNode> starts = cg.nodesByStationId().getOrDefault(fromStationId, Set.of());
        Set<GraphNode> ends = cg.nodesByStationId().getOrDefault(toStationId, Set.of());
        if (starts.isEmpty() || ends.isEmpty()) {
            return emptyResult(mode);
        }

        if (fromStationId.equals(toStationId)) {
            GraphNode first = starts.stream()
                    .sorted(Comparator.comparing(GraphNode::lineCode))
                    .findFirst().orElse(null);
            if (first == null) return emptyResult(mode);
            return toResult(mode, List.of(first), cg, versionId);
        }

        List<GraphNode> path = (mode == RouteMode.FEWEST_TRANSFERS)
                ? finder.findFewestTransfers(cg.graph(), starts, ends)
                : finder.findFewestStops(cg.graph(), starts, ends);

        if (path.isEmpty()) return emptyResult(mode);

        return toResult(mode, path, cg, versionId);
    }

    private RouteResult toResult(RouteMode mode, List<GraphNode> path, CachedGraph cg, Long versionId) {
        Map<GraphNode, Long> nodeToStationId = new HashMap<>();
        for (Map.Entry<Long, Set<GraphNode>> e : cg.nodesByStationId().entrySet()) {
            for (GraphNode n : e.getValue()) {
                nodeToStationId.put(n, e.getKey());
            }
        }

        List<RouteResult.Leg> legs = new ArrayList<>();
        List<String> transferPoints = new ArrayList<>();
        int totalStops = 0, totalTransfers = 0;

        List<RouteResult.Stop> currentLeg = new ArrayList<>();
        String currentLine = null;
        int sequence = 1;
        for (int i = 0; i < path.size(); i++) {
            GraphNode n = path.get(i);
            Long sid = nodeToStationId.get(n);
            if (currentLine == null) {
                currentLine = n.lineCode();
                currentLeg.add(new RouteResult.Stop(sid, n.stationName(), sequence++));
            } else if (n.lineCode().equals(currentLine)) {
                currentLeg.add(new RouteResult.Stop(sid, n.stationName(), sequence++));
                if (i > 0) totalStops++;
            } else {
                transferPoints.add(path.get(i - 1).stationName());
                legs.add(new RouteResult.Leg(currentLine, currentLeg));
                currentLine = n.lineCode();
                currentLeg = new ArrayList<>();
                currentLeg.add(new RouteResult.Stop(sid, n.stationName(), sequence++));
                totalTransfers++;
            }
        }
        if (!currentLeg.isEmpty()) legs.add(new RouteResult.Leg(currentLine, currentLeg));

        RouteResult.Estimated fare = estimateFare(versionId, totalStops);
        RouteResult.Estimated time = estimateTime(versionId, totalStops, totalTransfers);

        return new RouteResult(mode.name(), legs, transferPoints, totalStops, totalTransfers, fare, time);
    }

    private RouteResult.Estimated estimateFare(Long versionId, int totalStops) {
        String note = "Estimated fare — assumption; no official fare published";
        if (totalStops == 0) {
            return new RouteResult.Estimated("0.00", "INR", "ASSUMED", note);
        }
        List<FareRule> rules = fareRepo.findByVersionIdOrderByMinStopsAsc(versionId);
        BigDecimal amount = null;
        String currency = "INR";
        for (FareRule rule : rules) {
            if (totalStops >= rule.getMinStops() && totalStops <= rule.getMaxStops()) {
                amount = rule.getAmount();
                currency = rule.getCurrency();
                break;
            }
        }
        if (amount == null) {
            // fallback: last slab amount (largest stops) if no match
            if (!rules.isEmpty()) {
                amount = rules.get(rules.size() - 1).getAmount();
                currency = rules.get(rules.size() - 1).getCurrency();
            } else {
                amount = BigDecimal.ZERO;
            }
        }
        return new RouteResult.Estimated(amount.setScale(2).toPlainString(), currency, "ASSUMED", note);
    }

    private RouteResult.Estimated estimateTime(Long versionId, int totalStops, int totalTransfers) {
        int minPerStop = 3;
        int minPerTransfer = 5;
        var opt = timeRepo.findByVersionId(versionId);
        if (opt.isPresent()) {
            minPerStop = opt.get().getMinutesPerStop();
            minPerTransfer = opt.get().getMinutesPerTransfer();
        }
        int minutes = totalStops * minPerStop + totalTransfers * minPerTransfer;
        return new RouteResult.Estimated(String.valueOf(minutes), "MIN", "ASSUMED",
                "Estimated time: " + minPerStop + " min/stop + " + minPerTransfer +
                        " min/transfer (assumption)");
    }

    private RouteResult emptyResult(RouteMode mode) {
        return new RouteResult(mode.name(), List.of(), List.of(), 0, 0, null, null);
    }
}