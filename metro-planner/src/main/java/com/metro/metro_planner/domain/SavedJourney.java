package com.metro.metro_planner.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "saved_journey")
public class SavedJourney {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "version_id", nullable = false)
    private PlanVersion version;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "from_station_id", nullable = false)
    private Station fromStation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "to_station_id", nullable = false)
    private Station toStation;

    @Column(nullable = false, length = 30)
    private String mode;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected SavedJourney() { }

    public SavedJourney(AppUser user, PlanVersion version, Station fromStation, Station toStation, String mode) {
        this.user = user;
        this.version = version;
        this.fromStation = fromStation;
        this.toStation = toStation;
        this.mode = mode;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public PlanVersion getVersion() { return version; }
    public Station getFromStation() { return fromStation; }
    public Station getToStation() { return toStation; }
    public String getMode() { return mode; }
    public Instant getCreatedAt() { return createdAt; }
}