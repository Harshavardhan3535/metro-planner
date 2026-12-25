package com.metro.metro_planner.repository;
import com.metro.metro_planner.domain.PlanVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface PlanVersionRepository extends JpaRepository<PlanVersion, Long> {
    List<PlanVersion> findByCityId(Long cityId);
    boolean existsByCityIdAndLabel(Long cityId, String label);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from PlanVersion v where v.id = :id")
    Optional<PlanVersion> findByIdForUpdate(@Param("id") Long id);
}