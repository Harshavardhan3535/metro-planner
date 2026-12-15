package com.metro.metro_planner.repository;
import com.metro.metro_planner.domain.TravelTimeSetting;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface TravelTimeSettingRepository extends JpaRepository<TravelTimeSetting, Long> {
    Optional<TravelTimeSetting> findByVersionId(Long versionId);
}