package com.metro.metro_planner.graph;

public record GraphNode(String stationName, String lineCode) {
    @Override
    public String toString() {
        return lineCode + ":" + stationName;
    }
}