package com.metro.metro_planner.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "plan_version")
public class PlanVersion {

    public enum Status { DRAFT, PUBLISHED }
    public enum Origin { OFFICIAL, REPORTED, SCENARIO }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "city_id", nullable = false)
    private City city;

    @Column(nullable = false, length = 120)
    private String label;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Origin origin;

    @Column(name = "source_url", length = 500)
    private String sourceUrl;

    @Column(name = "captured_on")
    private LocalDate capturedOn;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Version
    @Column(name = "row_version", nullable = false)
    private Long rowVersion;

    protected PlanVersion() { }

    public PlanVersion(City city, String label, Status status, Origin origin, String sourceUrl, LocalDate capturedOn, String notes) {
        this.city = city;
        this.label = label;
        this.status = status;
        this.origin = origin;
        this.sourceUrl = sourceUrl;
        this.capturedOn = capturedOn;
        this.notes = notes;
        this.createdAt = Instant.now();
        this.rowVersion = 0L;
    }

    public Long getId() { return id; }
    public City getCity() { return city; }
    public String getLabel() { return label; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public Origin getOrigin() { return origin; }
    public String getSourceUrl() { return sourceUrl; }
    public LocalDate getCapturedOn() { return capturedOn; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Instant publishedAt) { this.publishedAt = publishedAt; }
    public Long getRowVersion() { return rowVersion; }
}