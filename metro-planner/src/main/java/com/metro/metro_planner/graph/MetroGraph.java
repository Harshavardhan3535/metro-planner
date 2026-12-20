package com.metro.metro_planner.graph;

import java.util.*;

public class MetroGraph {

    private final Map<GraphNode, List<GraphEdge>> adj = new HashMap<>();

    public void addNode(GraphNode node) {
        adj.computeIfAbsent(node, k -> new ArrayList<>());
    }

    /** Adds the edge in BOTH directions (lines are bidirectional). */
    public void addEdge(GraphNode from, GraphNode to, int stopCost, int transferCost) {
        adj.computeIfAbsent(from, k -> new ArrayList<>())
           .add(new GraphEdge(to, stopCost, transferCost));
        adj.computeIfAbsent(to, k -> new ArrayList<>())
           .add(new GraphEdge(from, stopCost, transferCost));
    }

    public List<GraphEdge> neighbors(GraphNode node) {
        return Collections.unmodifiableList(adj.getOrDefault(node, List.of()));
    }
    
    public Set<GraphNode> nodes() {
        return Collections.unmodifiableSet(adj.keySet());
    }
    
    public boolean contains(GraphNode node) {
        return adj.containsKey(node);
    }
}