package com.metro.metro_planner.graph;

public class TestGraphs {

    public static MetroGraph corridorsIIAndIII() {
        MetroGraph g = new MetroGraph();

        String[] c2 = {
            "Gurudwara", "Dwaraka Nagar", "RTC Complex",
            "Daba Gardens", "Saraswati Circle", "Purna Market", "Old Post Office"
        };
        String[] c3 = {
            "Thatichetlapalem", "New Railway Colony", "Visakhapatnam Railway Station",
            "Allipuram Junction", "RTC Complex", "Sampath Vinayak Temple",
            "Siripuram/VUDA", "Andhra University", "Chinna Waltair/RK Beach"
        };

        addLine(g, "II", c2);
        addLine(g, "III", c3);

        // Transfer at RTC Complex: stopCost 0, transferCost 1
        g.addEdge(new GraphNode("RTC Complex", "II"),
                  new GraphNode("RTC Complex", "III"), 0, 1);
        return g;
    }

    private static void addLine(MetroGraph g, String code, String[] stations) {
        for (int i = 0; i < stations.length - 1; i++) {
            g.addEdge(new GraphNode(stations[i], code),
                      new GraphNode(stations[i + 1], code), 1, 0);
        }
    }
}