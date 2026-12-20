package com.metro.metro_planner.graph;

import java.util.*;
import java.util.function.ToIntFunction;

public class RouteFinder {

    public List<GraphNode> findFewestStops(MetroGraph graph, GraphNode start, GraphNode end) {
        return findPath(graph, start, end, GraphEdge::stopCost);
    }

    public List<GraphNode> findFewestTransfers(MetroGraph graph, GraphNode start, GraphNode end) {
        return findPath(graph, start, end, GraphEdge::transferCost);
    }

    private List<GraphNode> findPath(MetroGraph graph, GraphNode start, GraphNode end,
                                     ToIntFunction<GraphEdge> costFn) {
        if (graph == null || start == null || end == null) {
            return List.of();
        }
        if (!graph.contains(start) || !graph.contains(end)) {
            return List.of();
        }
        if (start.equals(end)) {
            return List.of(start);
        }

        Map<GraphNode, Integer> dist = new HashMap<>();
        Map<GraphNode, GraphNode> cameFrom = new HashMap<>();
        Deque<GraphNode> deque = new ArrayDeque<>();

        dist.put(start, 0);
        deque.addFirst(start);

        while (!deque.isEmpty()) {
            GraphNode cur = deque.pollFirst();
            if (cur.equals(end)) {
                break;
            }

            int curDist = dist.get(cur);
            for (GraphEdge e : graph.neighbors(cur)) {
                int w = costFn.applyAsInt(e);
                int nd = curDist + w;
                if (nd < dist.getOrDefault(e.to(), Integer.MAX_VALUE)) {
                    dist.put(e.to(), nd);
                    cameFrom.put(e.to(), cur);
                    if (w == 0) {
                        deque.addFirst(e.to());
                    } else {
                        deque.addLast(e.to());
                    }
                }
            }
        }

        if (!cameFrom.containsKey(end)) {
            return List.of();
        }

        List<GraphNode> path = new ArrayList<>();
        GraphNode cur = end;
        while (cur != null) {
            path.add(cur);
            if (cur.equals(start)) {
                break;
            }
            cur = cameFrom.get(cur);
        }
        Collections.reverse(path);
        return path;
    }
}