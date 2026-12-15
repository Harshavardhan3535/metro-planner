package com.metro.metro_planner.repository;
import com.metro.metro_planner.domain.Station;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface StationRepository extends JpaRepository<Station, Long> {
    Optional<Station> findByCityIdAndNormalizedName(Long cityId, String normalizedName);
}