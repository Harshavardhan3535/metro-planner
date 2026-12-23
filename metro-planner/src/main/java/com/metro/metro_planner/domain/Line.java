package com.metro.metro_planner.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "line")
public class Line {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "version_id", nullable = false)
    private PlanVersion version;

    @Column(nullable = false, length = 20)
    private String code;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "length_km", precision = 8, scale = 2)
    private BigDecimal lengthKm;

    protected Line() { }

    public Line(PlanVersion version, String code, String name, BigDecimal lengthKm) {
        this.version = version;
        this.code = code;
        this.name = name;
        this.lengthKm = lengthKm;
    }

    public Long getId() { return id; }
    public PlanVersion getVersion() { return version; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public BigDecimal getLengthKm() { return lengthKm; }
    
    public void setName(String name) { this.name = name; }
    public void setLengthKm(BigDecimal lengthKm) { this.lengthKm = lengthKm; }
}