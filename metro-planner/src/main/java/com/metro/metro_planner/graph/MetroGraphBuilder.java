package com.metro.metro_planner.graph;

import java.util.*;

/**
 * Pure builder: takes pre-fetched line/stop data (no DB calls), returns a MetroGraph.
 * Input: Map<lineCode, List<StopRef>> where StopRef = (stationId, stationName, sequence).
 * - Adjacent stops on same line → ride edge (stopCost 1, transferCost 0)
 * - Same stationId on >1 lines → transfer edges pairwise (stopCost 0, transferCost 1)
 */
public class MetroGraphBuilder {

    public record StopRef(Long stationId, String stationName, int sequence) {}

    public record BuildResult(MetroGraph graph,
                              Map<Long, Set<GraphNode>> nodesByStationId) {}

    public BuildResult build(Map<String, List<StopRef>> stopsByLineCode) {
        MetroGraph graph = new MetroGraph();
        Map<Long, Set<GraphNode>> nodesByStation = new HashMap<>();

        // 1. add ride edges
        for (Map.Entry<String, List<StopRef>> entry : stopsByLineCode.entrySet()) {
            String code = entry.getKey();
            List<StopRef> stops = entry.getValue();
            for (int i = 0; i < stops.size() - 1; i++) {
                StopRef a = stops.get(i);
                StopRef b = stops.get(i + 1);
                GraphNode na = new GraphNode(a.stationName(), code);
                GraphNode nb = new GraphNode(b.stationName(), code);
                graph.addEdge(na, nb, 1, 0);
                nodesByStation.computeIfAbsent(a.stationId(), k -> new HashSet<>()).add(na);
                nodesByStation.computeIfAbsent(b.stationId(), k -> new HashSet<>()).add(nb);
            }
        }

        // 2. transfer edges: one pass over nodesByStation
        for (Map.Entry<Long, Set<GraphNode>> e : nodesByStation.entrySet()) {
            List<GraphNode> nodes = new ArrayList<>(e.getValue());
            for (int i = 0; i < nodes.size(); i++) {
                for (int j = i + 1; j < nodes.size(); j++) {
                    graph.addEdge(nodes.get(i), nodes.get(j), 0, 1);
                }
            }
        }

        return new BuildResult(graph, nodesByStation);
    }
}