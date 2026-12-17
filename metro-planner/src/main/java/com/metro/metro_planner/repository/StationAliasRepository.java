package com.metro.metro_planner.repository;
import com.metro.metro_planner.domain.StationAlias;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface StationAliasRepository extends JpaRepository<StationAlias, Long> {
    List<StationAlias> findByStationId(Long stationId);
    boolean existsByStationIdAndAliasName(Long stationId, String aliasName);
}