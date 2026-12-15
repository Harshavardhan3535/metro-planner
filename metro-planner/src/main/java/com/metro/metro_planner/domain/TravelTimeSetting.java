package com.metro.metro_planner.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "travel_time_setting")
public class TravelTimeSetting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "version_id", nullable = false, unique = true)
    private PlanVersion version;

    @Column(name = "minutes_per_stop", nullable = false)
    private Integer minutesPerStop;

    @Column(name = "minutes_per_transfer", nullable = false)
    private Integer minutesPerTransfer;

    @Column(nullable = false, length = 20)
    private String source = "ASSUMED";

    protected TravelTimeSetting() { }

    public TravelTimeSetting(PlanVersion version, Integer minutesPerStop, Integer minutesPerTransfer) {
        this.version = version;
        this.minutesPerStop = minutesPerStop;
        this.minutesPerTransfer = minutesPerTransfer;
    }

    public Long getId() { return id; }
    public PlanVersion getVersion() { return version; }
    public Integer getMinutesPerStop() { return minutesPerStop; }
    public void setMinutesPerStop(Integer minutesPerStop) { this.minutesPerStop = minutesPerStop; }
    public Integer getMinutesPerTransfer() { return minutesPerTransfer; }
    public void setMinutesPerTransfer(Integer minutesPerTransfer) { this.minutesPerTransfer = minutesPerTransfer; }
    public String getSource() { return source; }
}