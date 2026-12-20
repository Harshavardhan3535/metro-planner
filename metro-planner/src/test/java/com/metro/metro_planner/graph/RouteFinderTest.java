package com.metro.metro_planner.graph;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RouteFinderTest {

    private final RouteFinder finder = new RouteFinder();

    private static Set<GraphNode> one(GraphNode n) {
        return Set.of(n);
    }

    @Test
    void sameStation() {
        MetroGraph g = TestGraphs.corridorsIIAndIII();
        GraphNode start = new GraphNode("Gurudwara", "II");

        List<GraphNode> path = finder.findFewestStops(g, one(start), one(start));

        assertEquals(List.of(start), path);
        assertEquals(0, totalStopCost(g, path));
    }

    @Test
    void adjacentSameLine() {
        MetroGraph g = TestGraphs.corridorsIIAndIII();
        GraphNode start = new GraphNode("Gurudwara", "II");
        GraphNode end = new GraphNode("Dwaraka Nagar", "II");

        List<GraphNode> path = finder.findFewestStops(g, one(start), one(end));

        assertEquals(2, path.size());
        assertEquals(List.of(start, end), path);
        assertEquals(1, totalStopCost(g, path));
    }

    @Test
    void acrossOneLine() {
        MetroGraph g = TestGraphs.corridorsIIAndIII();
        GraphNode start = new GraphNode("Gurudwara", "II");
        GraphNode end = new GraphNode("Old Post Office", "II");

        List<GraphNode> path = finder.findFewestStops(g, one(start), one(end));

        assertEquals(7, path.size());
        assertEquals(6, totalStopCost(g, path));
    }

    @Test
    void acrossTransfer() {
        MetroGraph g = TestGraphs.corridorsIIAndIII();
        GraphNode start = new GraphNode("Gurudwara", "II");
        GraphNode end = new GraphNode("Andhra University", "III");

        List<GraphNode> path = finder.findFewestStops(g, one(start), one(end));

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

        List<GraphNode> path = finder.findFewestStops(g, one(unknown), one(end));

        assertTrue(path.isEmpty());
    }

    @Test
    void fewestTransfers_sameLine_zeroTransfers() {
        MetroGraph g = TestGraphs.corridorsIIAndIII();
        GraphNode start = new GraphNode("Gurudwara", "II");
        GraphNode end = new GraphNode("Old Post Office", "II");

        List<GraphNode> path = finder.findFewestTransfers(g, one(start), one(end));

        assertEquals(7, path.size());
        assertEquals(0, totalTransferCost(g, path));
        assertEquals(6, totalStopCost(g, path));
    }

    @Test
    void fewestTransfers_acrossLines_oneTransfer() {
        MetroGraph g = TestGraphs.corridorsIIAndIII();
        GraphNode start = new GraphNode("Gurudwara", "II");
        GraphNode end = new GraphNode("Andhra University", "III");

        List<GraphNode> path = finder.findFewestTransfers(g, one(start), one(end));

        assertTrue(path.contains(new GraphNode("RTC Complex", "II")));
        assertTrue(path.contains(new GraphNode("RTC Complex", "III")));
        assertEquals(1, totalTransferCost(g, path));
        assertEquals(5, totalStopCost(g, path));
    }

    @Test
    void fewestStops_unreachablePair_returnsEmpty() {
        MetroGraph g = new MetroGraph();
        g.addEdge(new GraphNode("A1", "A"), new GraphNode("A2", "A"), 1, 0);
        g.addEdge(new GraphNode("B1", "B"), new GraphNode("B2", "B"), 1, 0);

        List<GraphNode> path = finder.findFewestStops(
                g, one(new GraphNode("A1", "A")), one(new GraphNode("B2", "B")));

        assertTrue(path.isEmpty());
    }

    @Test
    void fewestTransfers_unknownNode_returnsEmpty() {
        MetroGraph g = TestGraphs.corridorsIIAndIII();
        GraphNode unknown = new GraphNode("NoSuchStation", "II");
        GraphNode end = new GraphNode("Old Post Office", "II");

        List<GraphNode> path = finder.findFewestTransfers(g, one(unknown), one(end));

        assertTrue(path.isEmpty());
    }

    @Test
    void multiTarget_endAtAnyLineNode_stationToStation() {
        MetroGraph g = new MetroGraph();
        String[] lineA = {"O", "a1", "a2", "a3", "D"};
        String[] lineB = {"a1", "D"};
        for (int i = 0; i < lineA.length - 1; i++)
            g.addEdge(new GraphNode(lineA[i], "A"), new GraphNode(lineA[i + 1], "A"), 1, 0);
        for (int i = 0; i < lineB.length - 1; i++)
            g.addEdge(new GraphNode(lineB[i], "B"), new GraphNode(lineB[i + 1], "B"), 1, 0);
        g.addEdge(new GraphNode("a1", "A"), new GraphNode("a1", "B"), 0, 1);
        g.addEdge(new GraphNode("D", "A"), new GraphNode("D", "B"), 0, 1);

        Set<GraphNode> starts = Set.of(new GraphNode("O", "A"));
        Set<GraphNode> ends = Set.of(new GraphNode("D", "A"), new GraphNode("D", "B"));

        List<GraphNode> fewestT = finder.findFewestTransfers(g, starts, ends);
        assertEquals(List.of(
                new GraphNode("O", "A"), new GraphNode("a1", "A"),
                new GraphNode("a2", "A"), new GraphNode("a3", "A"),
                new GraphNode("D", "A")), fewestT);

        List<GraphNode> fewestS = finder.findFewestStops(g, starts, ends);
        assertEquals(2, totalStopCost(g, fewestS));
        assertEquals(1, totalTransferCost(g, fewestS));
        assertEquals(List.of(
                new GraphNode("O", "A"), new GraphNode("a1", "A"),
                new GraphNode("a1", "B"), new GraphNode("D", "B")), fewestS);
    }

    @Test
    void stationToStation_0Transfers_whenGetOffAtInterchange() {
        MetroGraph g = TestGraphs.corridorsIIAndIII();
        Set<GraphNode> starts = Set.of(new GraphNode("Gurudwara", "II"));
        Set<GraphNode> ends = Set.of(
                new GraphNode("RTC Complex", "II"),
                new GraphNode("RTC Complex", "III"));

        List<GraphNode> path = finder.findFewestTransfers(g, starts, ends);

        assertEquals(3, path.size());
        assertEquals(2, totalStopCost(g, path));
        assertEquals(0, totalTransferCost(g, path));
    }

    @Test
    void fewestTransfers_synthetic_disagreement() {
        MetroGraph g = new MetroGraph();
        String[] lineA = {"S", "a1", "a2", "a3", "a4", "a5", "E"};
        for (int i = 0; i < lineA.length - 1; i++)
            g.addEdge(new GraphNode(lineA[i], "A"), new GraphNode(lineA[i + 1], "A"), 1, 0);
        g.addEdge(new GraphNode("S", "B"), new GraphNode("b1", "B"), 1, 0);
        g.addEdge(new GraphNode("b1", "B"), new GraphNode("X", "B"), 1, 0);
        g.addEdge(new GraphNode("X", "C"), new GraphNode("c1", "C"), 1, 0);
        g.addEdge(new GraphNode("c1", "C"), new GraphNode("E", "C"), 1, 0);
        g.addEdge(new GraphNode("X", "B"), new GraphNode("X", "C"), 0, 1);

        Set<GraphNode> starts = Set.of(new GraphNode("S", "A"), new GraphNode("S", "B"));
        Set<GraphNode> ends = Set.of(new GraphNode("E", "A"), new GraphNode("E", "C"));

        List<GraphNode> stopsMode = finder.findFewestStops(g, starts, ends);
        List<GraphNode> transfersMode = finder.findFewestTransfers(g, starts, ends);

        assertEquals(4, totalStopCost(g, stopsMode));
        assertEquals(1, totalTransferCost(g, stopsMode));

        assertEquals(6, totalStopCost(g, transfersMode));
        assertEquals(0, totalTransferCost(g, transfersMode));
    }

    @Test
    void reverseDirection_isSymmetric() {
        MetroGraph g = TestGraphs.corridorsIIAndIII();
        Set<GraphNode> a = Set.of(new GraphNode("Gurudwara", "II"));
        Set<GraphNode> b = Set.of(new GraphNode("Andhra University", "III"));
        List<GraphNode> forward = finder.findFewestStops(g, a, b);
        List<GraphNode> backward = finder.findFewestStops(g, b, a);
        assertEquals(totalStopCost(g, forward), totalStopCost(g, backward));
        assertEquals(totalTransferCost(g, forward), totalTransferCost(g, backward));
    }

    @Test
    void fewestStops_tieBreak_fewerTransfersWinsOnEqualStops() {
        // Line A: S - M - E (2 stops, 0 transfers)
        // Line B+C: S - X (B), X - E (C)  (2 stops, 1 transfer)
        // Both have 2 stops -> tie-break should choose A (0 transfers)
        MetroGraph g = new MetroGraph();
        g.addEdge(new GraphNode("S","A"), new GraphNode("M","A"), 1, 0);
        g.addEdge(new GraphNode("M","A"), new GraphNode("E","A"), 1, 0);

        g.addEdge(new GraphNode("S","B"), new GraphNode("X","B"), 1, 0);
        g.addEdge(new GraphNode("X","C"), new GraphNode("E","C"), 1, 0);
        g.addEdge(new GraphNode("X","B"), new GraphNode("X","C"), 0, 1);

        Set<GraphNode> starts = Set.of(new GraphNode("S","A"), new GraphNode("S","B"));
        Set<GraphNode> ends   = Set.of(new GraphNode("E","A"), new GraphNode("E","C"));

        List<GraphNode> path = finder.findFewestStops(g, starts, ends);

        // tie-break: must pick A (0 transfers), not B+C (1 transfer)
        assertEquals(List.of(
                new GraphNode("S","A"), new GraphNode("M","A"), new GraphNode("E","A")), path);
        assertEquals(2, totalStopCost(g, path));
        assertEquals(0, totalTransferCost(g, path));
    }

    @Test
    void fewestTransfers_tieBreak_fewerStopsWinsOnEqualTransfers() {
        // Line A: S - a1 - a2 - E (3 stops, 0 transfers)
        // Line B: S - b1 - E       (2 stops, 0 transfers)
        // Both routes have 0 transfers -> tie-break should pick B (2 stops)
        MetroGraph g = new MetroGraph();
        g.addEdge(new GraphNode("S","A"), new GraphNode("a1","A"), 1, 0);
        g.addEdge(new GraphNode("a1","A"), new GraphNode("a2","A"), 1, 0);
        g.addEdge(new GraphNode("a2","A"), new GraphNode("E","A"), 1, 0);

        g.addEdge(new GraphNode("S","B"), new GraphNode("b1","B"), 1, 0);
        g.addEdge(new GraphNode("b1","B"), new GraphNode("E","B"), 1, 0);

        Set<GraphNode> starts = Set.of(new GraphNode("S","A"), new GraphNode("S","B"));
        Set<GraphNode> ends   = Set.of(new GraphNode("E","A"), new GraphNode("E","B"));

        List<GraphNode> path = finder.findFewestTransfers(g, starts, ends);

        // tie-break: must pick B (2 stops), not A (3 stops)
        assertEquals(List.of(
                new GraphNode("S","B"), new GraphNode("b1","B"), new GraphNode("E","B")), path);
        assertEquals(0, totalTransferCost(g, path));
        assertEquals(2, totalStopCost(g, path));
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