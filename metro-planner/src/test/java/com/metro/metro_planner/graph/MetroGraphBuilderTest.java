package com.metro.metro_planner.graph;

import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class MetroGraphBuilderTest {

    @Test
    void buildsRideEdgesPerLine() {
        Map<String, List<MetroGraphBuilder.StopRef>> input = new LinkedHashMap<>();
        input.put("A", List.of(
                new MetroGraphBuilder.StopRef(1L, "S", 1),
                new MetroGraphBuilder.StopRef(2L, "M", 2),
                new MetroGraphBuilder.StopRef(3L, "E", 3)));

        MetroGraphBuilder.BuildResult r = new MetroGraphBuilder().build(input);

        GraphNode s = new GraphNode("S", "A");
        GraphNode m = new GraphNode("M", "A");
        GraphNode e = new GraphNode("E", "A");

        assertTrue(r.graph().contains(s));
        assertTrue(r.graph().contains(m));
        assertTrue(r.graph().contains(e));

        assertTrue(r.graph().neighbors(s).stream().anyMatch(x ->
                x.to().equals(m) && x.stopCost() == 1 && x.transferCost() == 0));
        assertTrue(r.graph().neighbors(m).stream().anyMatch(x -> x.to().equals(s)));
        assertTrue(r.graph().neighbors(m).stream().anyMatch(x -> x.to().equals(e)));
    }

    @Test
    void derivesTransferEdgesForSharedStations() {
        Map<String, List<MetroGraphBuilder.StopRef>> input = new LinkedHashMap<>();
        input.put("A", List.of(
                new MetroGraphBuilder.StopRef(1L, "S", 1),
                new MetroGraphBuilder.StopRef(2L, "X", 2)));
        input.put("B", List.of(
                new MetroGraphBuilder.StopRef(2L, "X", 1),
                new MetroGraphBuilder.StopRef(3L, "E", 2)));
        input.put("C", List.of(
                new MetroGraphBuilder.StopRef(2L, "X", 1),
                new MetroGraphBuilder.StopRef(4L, "F", 2)));

        MetroGraphBuilder.BuildResult r = new MetroGraphBuilder().build(input);

        GraphNode xA = new GraphNode("X", "A");
        GraphNode xB = new GraphNode("X", "B");
        GraphNode xC = new GraphNode("X", "C");

        int transferEdgesAtX = 0;
        for (GraphNode n : List.of(xA, xB, xC)) {
            transferEdgesAtX += (int) r.graph().neighbors(n).stream()
                    .filter(e -> e.stopCost() == 0 && e.transferCost() == 1)
                    .count();
        }
        assertEquals(6, transferEdgesAtX);
        assertEquals(Set.of(xA, xB, xC), r.nodesByStationId().get(2L));
    }

    @Test
    void noTransferEdgeForSingleLineStation() {
        Map<String, List<MetroGraphBuilder.StopRef>> input = new LinkedHashMap<>();
        input.put("A", List.of(
                new MetroGraphBuilder.StopRef(1L, "S", 1),
                new MetroGraphBuilder.StopRef(2L, "E", 2)));

        MetroGraphBuilder.BuildResult r = new MetroGraphBuilder().build(input);

        long transferCount = r.graph().nodes().stream()
                .flatMap(n -> r.graph().neighbors(n).stream())
                .filter(e -> e.transferCost() == 1)
                .count();
        assertEquals(0, transferCount);
    }
}