package com.metro.metro_planner.graph;

import java.util.*;
import java.util.function.Function;

public class RouteFinder {

    public record EdgeCost(GraphEdge edge) {
        public PathCost asStops()     { return new PathCost(edge.stopCost(),     edge.transferCost()); }
        public PathCost asTransfers() { return new PathCost(edge.transferCost(), edge.stopCost()); }
    }

    public List<GraphNode> findFewestStops(MetroGraph graph, Set<GraphNode> starts, Set<GraphNode> ends) {
        return findRoute(graph, starts, ends, EdgeCost::asStops);
    }

    public List<GraphNode> findFewestTransfers(MetroGraph graph, Set<GraphNode> starts, Set<GraphNode> ends) {
        return findRoute(graph, starts, ends, EdgeCost::asTransfers);
    }

    private List<GraphNode> findRoute(MetroGraph graph, Set<GraphNode> starts, Set<GraphNode> ends,
                                      Function<EdgeCost, PathCost> costFn) {
        if (graph == null || starts == null || ends == null || starts.isEmpty() || ends.isEmpty()) {
            return List.of();
        }
        Set<GraphNode> validStarts = new HashSet<>();
        for (GraphNode s : starts) if (graph.contains(s)) validStarts.add(s);
        Set<GraphNode> validEnds = new HashSet<>();
        for (GraphNode e : ends) if (graph.contains(e)) validEnds.add(e);
        if (validStarts.isEmpty() || validEnds.isEmpty()) return List.of();

        Map<GraphNode, PathCost> best = new HashMap<>();
        Map<GraphNode, GraphNode> cameFrom = new HashMap<>();
        PriorityQueue<GraphState> pq = new PriorityQueue<>(
                Comparator.comparing(GraphState::cost));

        for (GraphNode s : validStarts) {
            best.put(s, PathCost.ZERO);
            pq.add(new GraphState(s, PathCost.ZERO));
        }

        GraphNode reachedEnd = null;
        while (!pq.isEmpty()) {
            GraphState cur = pq.poll();
            GraphNode node = cur.node();
            PathCost recorded = best.get(node);
            if (recorded == null || cur.cost().compareTo(recorded) > 0) continue;
            if (validEnds.contains(node)) { reachedEnd = node; break; }
            for (GraphEdge e : graph.neighbors(node)) {
                PathCost step = costFn.apply(new EdgeCost(e));
                PathCost nd = cur.cost().plus(step);
                PathCost prev = best.get(e.to());
                if (prev == null || nd.compareTo(prev) < 0) {
                    best.put(e.to(), nd);
                    cameFrom.put(e.to(), node);
                    pq.add(new GraphState(e.to(), nd));
                }
            }
        }

        if (reachedEnd == null) return List.of();

        List<GraphNode> path = new ArrayList<>();
        GraphNode cur = reachedEnd;
        while (cur != null) {
            path.add(cur);
            if (!cameFrom.containsKey(cur)) break;
            cur = cameFrom.get(cur);
        }
        Collections.reverse(path);
        return path;
    }
}