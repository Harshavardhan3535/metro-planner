package com.metro.metro_planner.repository;

import com.metro.metro_planner.domain.Line;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface LineRepository extends JpaRepository<Line, Long> {
    List<Line> findByVersionIdOrderByCodeAsc(Long versionId);
    Optional<Line> findByVersionIdAndCode(Long versionId, String code);
    boolean existsByVersionIdAndCode(Long versionId, String code);
}