package com.metro.metro_planner.repository;

import com.metro.metro_planner.domain.FareRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FareRuleRepository extends JpaRepository<FareRule, Long> {
    List<FareRule> findByVersionIdOrderByMinStopsAsc(Long versionId);
}