package com.metro.metro_planner.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "station_alias")
public class StationAlias {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "station_id", nullable = false)
    private Station station;

    @Column(name = "alias_name", nullable = false, length = 200)
    private String aliasName;

    protected StationAlias() { }

    public StationAlias(Station station, String aliasName) {
        this.station = station;
        this.aliasName = aliasName;
    }

    public Long getId() { return id; }
    public Station getStation() { return station; }
    public String getAliasName() { return aliasName; }
}