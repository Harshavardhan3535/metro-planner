package com.metro.metro_planner.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "fare_rule")
public class FareRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "version_id", nullable = false)
    private PlanVersion version;

    @Column(name = "min_stops", nullable = false)
    private Integer minStops;

    @Column(name = "max_stops", nullable = false)
    private Integer maxStops;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency = "INR";

    @Column(nullable = false, length = 20)
    private String source = "ASSUMED";

    @Column(columnDefinition = "TEXT")
    private String notes;

    protected FareRule() { }

    public FareRule(PlanVersion version, Integer minStops, Integer maxStops, BigDecimal amount, String notes) {
        this.version = version;
        this.minStops = minStops;
        this.maxStops = maxStops;
        this.amount = amount;
        this.notes = notes;
    }

    public Long getId() { return id; }
    public PlanVersion getVersion() { return version; }
    public Integer getMinStops() { return minStops; }
    public Integer getMaxStops() { return maxStops; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public String getSource() { return source; }
    public String getNotes() { return notes; }
}