package com.metro.metro_planner.graph;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class RouteFinderTest {

    private final RouteFinder finder = new RouteFinder();

    @Test
    void sameStation() {
        MetroGraph g = TestGraphs.corridorsIIAndIII();
        GraphNode start = new GraphNode("Gurudwara", "II");

        List<GraphNode> path = finder.findFewestStops(g, start, start);

        assertEquals(List.of(start), path);
        assertEquals(0, totalStopCost(g, path));
    }

    @Test
    void adjacentSameLine() {
        MetroGraph g = TestGraphs.corridorsIIAndIII();
        GraphNode start = new GraphNode("Gurudwara", "II");
        GraphNode end = new GraphNode("Dwaraka Nagar", "II");

        List<GraphNode> path = finder.findFewestStops(g, start, end);

        assertEquals(2, path.size());
        assertEquals(List.of(start, end), path);
        assertEquals(1, totalStopCost(g, path));
    }

    @Test
    void acrossOneLine() {
        MetroGraph g = TestGraphs.corridorsIIAndIII();
        GraphNode start = new GraphNode("Gurudwara", "II");
        GraphNode end = new GraphNode("Old Post Office", "II");

        List<GraphNode> path = finder.findFewestStops(g, start, end);

        assertEquals(7, path.size());
        assertEquals(6, totalStopCost(g, path));
    }

    @Test
    void acrossTransfer() {
        MetroGraph g = TestGraphs.corridorsIIAndIII();
        GraphNode start = new GraphNode("Gurudwara", "II");
        GraphNode end = new GraphNode("Andhra University", "III");

        List<GraphNode> path = finder.findFewestStops(g, start, end);

        assertTrue(path.contains(new GraphNode("RTC Complex", "II")));
        assertTrue(path.contains(new GraphNode("RTC Complex", "III")));
        assertEquals(5, totalStopCost(g, path));
        assertEquals(1, totalTransferCost(g, path));
    }

    @Test
    void unknownNode() {
        MetroGraph g = TestGraphs.corridorsIIAndIII();
        GraphNode unknown = new GraphNode("NoSuchStation", "II");
        GraphNode end = new GraphNode("Old Post Office", "II");

        List<GraphNode> path = finder.findFewestStops(g, unknown, end);

        assertTrue(path.isEmpty());
    }
    
    @Test
    void fewestTransfers_sameLine_zeroTransfers() {
        MetroGraph g = TestGraphs.corridorsIIAndIII();
        GraphNode start = new GraphNode("Gurudwara", "II");
        GraphNode end = new GraphNode("Old Post Office", "II");

        List<GraphNode> path = finder.findFewestTransfers(g, start, end);

        assertEquals(7, path.size());
        assertEquals(0, totalTransferCost(g, path));
        assertEquals(6, totalStopCost(g, path));
    }

    @Test
    void fewestTransfers_acrossLines_oneTransfer() {
        MetroGraph g = TestGraphs.corridorsIIAndIII();
        GraphNode start = new GraphNode("Gurudwara", "II");
        GraphNode end = new GraphNode("Andhra University", "III");

        List<GraphNode> path = finder.findFewestTransfers(g, start, end);

        assertTrue(path.contains(new GraphNode("RTC Complex", "II")));
        assertTrue(path.contains(new GraphNode("RTC Complex", "III")));
        assertEquals(1, totalTransferCost(g, path));
        assertEquals(5, totalStopCost(g, path));
    }
    
    @Test
    void fewestStops_unreachablePair_returnsEmpty() {
        MetroGraph g = new MetroGraph();
        // Component 1
        g.addEdge(new GraphNode("A1", "A"), new GraphNode("A2", "A"), 1, 0);
        // Disconnected component 2
        g.addEdge(new GraphNode("B1", "B"), new GraphNode("B2", "B"), 1, 0);

        List<GraphNode> path = finder.findFewestStops(
                g, new GraphNode("A1", "A"), new GraphNode("B2", "B"));

        assertTrue(path.isEmpty());
    }

    @Test
    void fewestTransfers_unknownNode_returnsEmpty() {
        MetroGraph g = TestGraphs.corridorsIIAndIII();
        GraphNode unknown = new GraphNode("NoSuchStation", "II");
        GraphNode end = new GraphNode("Old Post Office", "II");

        List<GraphNode> path = finder.findFewestTransfers(g, unknown, end);

        assertTrue(path.isEmpty());
    }

    private static int totalStopCost(MetroGraph g, List<GraphNode> path) {
        int total = 0;
        for (int i = 0; i < path.size() - 1; i++) {
            GraphNode from = path.get(i);
            GraphNode to = path.get(i + 1);
            GraphEdge edge = g.neighbors(from).stream()
                    .filter(e -> e.to().equals(to))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("Missing edge: " + from + " -> " + to));
            total += edge.stopCost();
        }
        return total;
    }

    private static int totalTransferCost(MetroGraph g, List<GraphNode> path) {
        int total = 0;
        for (int i = 0; i < path.size() - 1; i++) {
            GraphNode from = path.get(i);
            GraphNode to = path.get(i + 1);
            GraphEdge edge = g.neighbors(from).stream()
                    .filter(e -> e.to().equals(to))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("Missing edge: " + from + " -> " + to));
            total += edge.transferCost();
        }
        return total;
    }
}