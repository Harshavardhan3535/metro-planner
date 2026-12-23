package com.metro.metro_planner.repository;
import com.metro.metro_planner.domain.LineStation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface LineStationRepository extends JpaRepository<LineStation, Long> {
    List<LineStation> findByLineIdOrderBySequenceNoAsc(Long lineId);
    List<LineStation> findByStationId(Long stationId);
    boolean existsByLineIdAndSequenceNo(Long lineId, Integer sequenceNo);
    boolean existsByStationId(Long stationId);
    void deleteByLineId(Long lineId);
}