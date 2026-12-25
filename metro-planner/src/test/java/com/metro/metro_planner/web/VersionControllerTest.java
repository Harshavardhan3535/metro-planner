package com.metro.metro_planner.web;

import com.metro.metro_planner.domain.PlanVersion;
import com.metro.metro_planner.repository.LineRepository;
import com.metro.metro_planner.repository.LineStationRepository;
import com.metro.metro_planner.repository.PlanVersionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VersionControllerTest {

    private final PlanVersionRepository versionRepo = mock(PlanVersionRepository.class);
    private final LineRepository lineRepo = mock(LineRepository.class);
    private final LineStationRepository lsRepo = mock(LineStationRepository.class);
    private final VersionController ctrl = new VersionController(versionRepo, lineRepo, lsRepo);

    private PlanVersion v(PlanVersion.Status status) {
        PlanVersion p = mock(PlanVersion.class);
        doReturn(status).when(p).getStatus();
        return p;
    }

    @Test
    void linesForVersion_draft_returns403() {
        PlanVersion v = v(PlanVersion.Status.DRAFT);
        when(versionRepo.findById(1L)).thenReturn(Optional.of(v));
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> ctrl.linesForVersion(1L));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void lineStations_draft_returns403() {
        PlanVersion v = v(PlanVersion.Status.DRAFT);
        when(versionRepo.findById(1L)).thenReturn(Optional.of(v));
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> ctrl.lineStations(1L, 30L));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }
}