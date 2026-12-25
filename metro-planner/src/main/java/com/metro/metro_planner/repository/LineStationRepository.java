package com.metro.metro_planner.repository;
import com.metro.metro_planner.domain.LineStation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LineStationRepository extends JpaRepository<LineStation, Long> {
	@Modifying
	@Query("delete from LineStation ls where ls.line.id = :lineId")
	void deleteByLineIdBulk(@Param("lineId") Long lineId);
	@Query("select ls from LineStation ls join fetch ls.station where ls.line.id = :lineId order by ls.sequenceNo")
	List<LineStation> findByLineIdWithStation(@Param("lineId") Long lineId);
    List<LineStation> findByLineIdOrderBySequenceNoAsc(Long lineId);
    List<LineStation> findByStationId(Long stationId);
    boolean existsByLineIdAndSequenceNo(Long lineId, Integer sequenceNo);
    boolean existsByStationId(Long stationId);
    void deleteByLineId(Long lineId);
}