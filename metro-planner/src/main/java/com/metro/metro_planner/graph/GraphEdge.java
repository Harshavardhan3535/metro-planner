package com.metro.metro_planner.graph;

public record GraphEdge(
        GraphNode to,
        int stopCost,
        int transferCost
) {}