package com.metro.metro_planner.graph;

public record PathCost(int primary, int secondary) implements Comparable<PathCost> {

    public static final PathCost ZERO = new PathCost(0, 0);

    public PathCost plus(PathCost other) {
        return new PathCost(primary + other.primary, secondary + other.secondary);
    }

//    @Override
//    public int compareTo(PathCost o) {
//        int c = Integer.compare(this.primary, o.primary);
//        return c != 0 ? c : Integer.compare(this.secondary, o.secondary);
//    }
//    @Override
//    public int compareTo(PathCost o) {
//        return Integer.compare(this.primary, o.primary);
//    }
    @Override
    public int compareTo(PathCost o) {
        int c = Integer.compare(this.primary, o.primary);
        return c != 0 ? c : Integer.compare(this.secondary, o.secondary);
    }
}