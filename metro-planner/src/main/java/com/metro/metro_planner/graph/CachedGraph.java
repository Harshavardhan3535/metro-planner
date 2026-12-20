package com.metro.metro_planner.graph;

import java.util.Map;
import java.util.Set;

/** Cached value: graph + stationId→nodes index. */
public record CachedGraph(MetroGraph graph,
                          Map<Long, Set<GraphNode>> nodesByStationId) {}