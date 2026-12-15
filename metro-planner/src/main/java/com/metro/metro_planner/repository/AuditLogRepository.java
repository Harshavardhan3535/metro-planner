package com.metro.metro_planner.repository;
import com.metro.metro_planner.domain.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findByVersionIdOrderByCreatedAtDesc(Long versionId);
}