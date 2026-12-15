package com.metro.metro_planner.repository;
import com.metro.metro_planner.domain.SavedJourney;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface SavedJourneyRepository extends JpaRepository<SavedJourney, Long> {
    List<SavedJourney> findByUserId(Long userId);
}