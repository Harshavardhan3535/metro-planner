package com.metro.metro_planner.web;

import com.metro.metro_planner.domain.PlanVersion;
import com.metro.metro_planner.repository.PlanVersionRepository;
import com.metro.metro_planner.repository.StationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StationControllerTest {

    private final StationRepository stationRepo = mock(StationRepository.class);
    private final PlanVersionRepository versionRepo = mock(PlanVersionRepository.class);
    private final StationController ctrl = new StationController(stationRepo, versionRepo);

    @Test
    void search_draft_returns403() {
        PlanVersion v = mock(PlanVersion.class);
        doReturn(PlanVersion.Status.DRAFT).when(v).getStatus();
        when(versionRepo.findById(1L)).thenReturn(Optional.of(v));
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> ctrl.search(1L, null, 0, 5));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }
}