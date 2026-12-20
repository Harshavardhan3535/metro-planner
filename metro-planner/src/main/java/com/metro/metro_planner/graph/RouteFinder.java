package com.metro.metro_planner.graph;

import java.util.*;

public class RouteFinder {

    public List<GraphNode> findFewestStops(MetroGraph graph,
                                           GraphNode start,
                                           GraphNode end) {
        // 1. Edge cases
        if (graph == null || start == null || end == null) {
            return List.of();
        }
        if (!graph.contains(start) || !graph.contains(end)) {
            return List.of();
        }
        if (start.equals(end)) {
            return List.of(start);
        }

        // 2. 0-1 BFS setup
        Map<GraphNode, Integer> dist = new HashMap<>();
        Map<GraphNode, GraphNode> cameFrom = new HashMap<>();
        Deque<GraphNode> deque = new ArrayDeque<>();

        dist.put(start, 0);
        deque.addFirst(start);

        // 3. Process queue.
        // 0-cost edges go to the front, 1-cost edges go to the back.
        // The deque stays ordered by distance, so when `end` is popped,
        // its shortest stopCost is final -> early exit is valid.
        while (!deque.isEmpty()) {
            GraphNode cur = deque.pollFirst();
            if (cur.equals(end)) {
                break;
            }

            int curDist = dist.get(cur);
            for (GraphEdge e : graph.neighbors(cur)) {
                int nd = curDist + e.stopCost();
                if (nd < dist.getOrDefault(e.to(), Integer.MAX_VALUE)) {
                    dist.put(e.to(), nd);
                    cameFrom.put(e.to(), cur);
                    if (e.stopCost() == 0) {
                        deque.addFirst(e.to());
                    } else {
                        deque.addLast(e.to());
                    }
                }
            }
        }

        // 4. Reconstruct path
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
    public List<GraphNode> findFewestTransfers(MetroGraph graph,
            GraphNode start,
            GraphNode end) {
		if (graph == null || start == null || end == null) {
			return List.of();
		}
		if (!graph.contains(start) || !graph.contains(end)) {
			return List.of();
		}
		if (start.equals(end)) {
			return List.of(start);
		}

		Map<GraphNode, Integer> dist = new HashMap<>(); // transfer cost so far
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
				int nd = curDist + e.transferCost(); // <-- minimize transfers, not stops
				if (nd < dist.getOrDefault(e.to(), Integer.MAX_VALUE)) {
					dist.put(e.to(), nd);
					cameFrom.put(e.to(), cur);
					if (e.transferCost() == 0) {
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