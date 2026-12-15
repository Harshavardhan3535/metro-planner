package com.metro.metro_planner.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "line_station")
public class LineStation {

    public enum DistanceBasis { OFFICIAL, ESTIMATED, UNKNOWN }
    public enum Confidence { HIGH, MEDIUM, LOW }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "line_id", nullable = false)
    private Line line;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "station_id", nullable = false)
    private Station station;

    @Column(name = "sequence_no", nullable = false)
    private Integer sequenceNo;

    @Column(name = "distance_from_previous_km", precision = 8, scale = 2)
    private BigDecimal distanceFromPreviousKm;

    @Enumerated(EnumType.STRING)
    @Column(name = "distance_basis", nullable = false, length = 20)
    private DistanceBasis distanceBasis = DistanceBasis.UNKNOWN;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Confidence confidence = Confidence.MEDIUM;

    protected LineStation() { }

    public LineStation(Line line, Station station, Integer sequenceNo, Confidence confidence) {
        this.line = line;
        this.station = station;
        this.sequenceNo = sequenceNo;
        this.confidence = confidence;
    }

    public Long getId() { return id; }
    public Line getLine() { return line; }
    public Station getStation() { return station; }
    public Integer getSequenceNo() { return sequenceNo; }
    public void setSequenceNo(Integer sequenceNo) { this.sequenceNo = sequenceNo; }
    public BigDecimal getDistanceFromPreviousKm() { return distanceFromPreviousKm; }
    public void setDistanceFromPreviousKm(BigDecimal distanceFromPreviousKm) { this.distanceFromPreviousKm = distanceFromPreviousKm; }
    public DistanceBasis getDistanceBasis() { return distanceBasis; }
    public void setDistanceBasis(DistanceBasis distanceBasis) { this.distanceBasis = distanceBasis; }
    public Confidence getConfidence() { return confidence; }
    public void setConfidence(Confidence confidence) { this.confidence = confidence; }
}