package com.metro.metro_planner.repository;
import com.metro.metro_planner.domain.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findByVersionIdOrderByCreatedAtDesc(Long versionId);
    @EntityGraph(attributePaths = {"user", "version"})
    Page<AuditLog> findByVersionId(Long versionId, Pageable pageable);
    @EntityGraph(attributePaths = {"user", "version"})
    Page<AuditLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
}