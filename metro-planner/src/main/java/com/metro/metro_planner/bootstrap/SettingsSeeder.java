package com.metro.metro_planner.bootstrap;

import com.metro.metro_planner.domain.*;
import com.metro.metro_planner.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class SettingsSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SettingsSeeder.class);

    private final PlanVersionRepository versionRepo;
    private final FareRuleRepository fareRepo;
    private final TravelTimeSettingRepository timeRepo;

    public SettingsSeeder(PlanVersionRepository versionRepo,
                          FareRuleRepository fareRepo,
                          TravelTimeSettingRepository timeRepo) {
        this.versionRepo = versionRepo;
        this.fareRepo = fareRepo;
        this.timeRepo = timeRepo;
    }

    @Override
    public void run(String... args) {
        List<PlanVersion> versions = versionRepo.findAll();
        for (PlanVersion v : versions) {
            if (fareRepo.findByVersionIdOrderByMinStopsAsc(v.getId()).isEmpty()) {
                seedFareRules(v);
            }
            if (timeRepo.findByVersionId(v.getId()).isEmpty()) {
                timeRepo.save(new TravelTimeSetting(v, 3, 5)); // 3 min/stop, 5 min/transfer
                log.info("Seeded travel_time_setting for version {} (3 min/stop, 5 min/transfer, ASSUMED)", v.getLabel());
            }
        }
    }

    private void seedFareRules(PlanVersion v) {
        // Example ASSUMED fare slabs by number of stops
        record Slab(int min, int max, String amount) {}
        List<Slab> slabs = List.of(
                new Slab(1, 3, "15"),
                new Slab(4, 8, "25"),
                new Slab(9, 15, "35"),
                new Slab(16, 999, "45")
        );
        for (Slab s : slabs) {
            FareRule rule = new FareRule(v, s.min(), s.max(), new BigDecimal(s.amount()),
                    "example slab by stop count — assumption");
            fareRepo.save(rule);
        }
        log.info("Seeded {} fare_rule slabs for version {} (ASSUMED)", slabs.size(), v.getLabel());
    }
}