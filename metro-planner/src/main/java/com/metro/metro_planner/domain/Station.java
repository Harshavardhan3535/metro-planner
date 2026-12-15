package com.metro.metro_planner.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "station")
public class Station {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "city_id", nullable = false)
    private City city;

    @Column(name = "canonical_name", nullable = false, length = 200)
    private String canonicalName;

    @Column(name = "normalized_name", nullable = false, length = 200)
    private String normalizedName;

    @Column
    private Double latitude;

    @Column
    private Double longitude;

    protected Station() { }

    public Station(City city, String canonicalName, String normalizedName) {
        this.city = city;
        this.canonicalName = canonicalName;
        this.normalizedName = normalizedName;
    }

    public Long getId() { return id; }
    public City getCity() { return city; }
    public String getCanonicalName() { return canonicalName; }
    public void setCanonicalName(String canonicalName) { this.canonicalName = canonicalName; }
    public String getNormalizedName() { return normalizedName; }
    public void setNormalizedName(String normalizedName) { this.normalizedName = normalizedName; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
}