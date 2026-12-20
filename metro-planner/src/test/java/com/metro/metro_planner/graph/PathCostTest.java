package com.metro.metro_planner.graph;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PathCostTest {

    @Test
    void zeroIsNeutralOnPlus() {
        PathCost a = new PathCost(3, 5);
        assertEquals(a, a.plus(PathCost.ZERO));
        assertEquals(a, PathCost.ZERO.plus(a));
    }

    @Test
    void plusAddsComponentwise() {
        assertEquals(new PathCost(3, 5), new PathCost(1, 2).plus(new PathCost(2, 3)));
    }

    @Test
    void compareTo_primaryFirst() {
        assertTrue(new PathCost(2, 0).compareTo(new PathCost(3, 0)) < 0);
        assertTrue(new PathCost(3, 0).compareTo(new PathCost(2, 0)) > 0);
        assertEquals(0, new PathCost(2, 5).compareTo(new PathCost(2, 5)));
    }

    @Test
    void compareTo_secondaryTieBreak() {
        // Primary equal -> secondary decides (this is what the mutation check tests)
        assertTrue(new PathCost(2, 0).compareTo(new PathCost(2, 1)) < 0);
        assertTrue(new PathCost(2, 1).compareTo(new PathCost(2, 0)) > 0);
        assertEquals(0, new PathCost(2, 1).compareTo(new PathCost(2, 1)));
    }
}