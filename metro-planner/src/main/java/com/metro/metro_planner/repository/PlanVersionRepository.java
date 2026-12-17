package com.metro.metro_planner.repository;
import com.metro.metro_planner.domain.PlanVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface PlanVersionRepository extends JpaRepository<PlanVersion, Long> {
    List<PlanVersion> findByCityId(Long cityId);
    boolean existsByCityIdAndLabel(Long cityId, String label);
}