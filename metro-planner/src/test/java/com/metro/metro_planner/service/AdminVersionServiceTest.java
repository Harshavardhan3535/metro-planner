package com.metro.metro_planner.service;

import com.metro.metro_planner.domain.*;
import com.metro.metro_planner.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class AdminVersionServiceTest {

    private final PlanVersionRepository versionRepo = mock(PlanVersionRepository.class);
    private final LineRepository lineRepo = mock(LineRepository.class);
    private final LineStationRepository lsRepo = mock(LineStationRepository.class);
    private final StationRepository stationRepo = mock(StationRepository.class);
    private final FareRuleRepository fareRepo = mock(FareRuleRepository.class);
    private final TravelTimeSettingRepository timeRepo = mock(TravelTimeSettingRepository.class);
    private final AuditLogService audit = mock(AuditLogService.class);
    private final MetroGraphCacheService cache = mock(MetroGraphCacheService.class);

    private final AdminVersionService svc = new AdminVersionService(
            versionRepo, lineRepo, lsRepo, stationRepo, fareRepo, timeRepo, audit, cache);

    private PlanVersion version(PlanVersion.Status status, Long id, String label) {
        City city = mock(City.class);
        doReturn(1L).when(city).getId();
        PlanVersion v = mock(PlanVersion.class);
        doReturn(status).when(v).getStatus();
        doReturn(id).when(v).getId();
        doReturn(label).when(v).getLabel();
        doReturn(city).when(v).getCity();
        return v;
    }

    @Test
    void clone_publishedVersion_createsDraft() {
        PlanVersion src = version(PlanVersion.Status.PUBLISHED, 1L, "v1");
        when(versionRepo.findByIdForUpdate(1L)).thenReturn(Optional.of(src));
        when(versionRepo.existsByCityIdAndLabel(1L, "v2")).thenReturn(false);
        PlanVersion saved = version(PlanVersion.Status.DRAFT, 2L, "v2");
        when(versionRepo.save(any(PlanVersion.class))).thenReturn(saved);
        when(lineRepo.findByVersionIdOrderByCodeAsc(1L)).thenReturn(List.of());

        PlanVersion out = svc.cloneVersion(1L, "v2", 99L);

        assertEquals(PlanVersion.Status.DRAFT, out.getStatus());
        verify(audit).record(eq(99L), eq("CLONE_VERSION"), eq("plan_version"), eq(2L), eq(2L), anyString());
    }

    @Test
    void clone_duplicateLabel_returns409() {
        PlanVersion src = version(PlanVersion.Status.PUBLISHED, 1L, "v1");
        when(versionRepo.findByIdForUpdate(1L)).thenReturn(Optional.of(src));
        when(versionRepo.existsByCityIdAndLabel(1L, "v1")).thenReturn(true);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> svc.cloneVersion(1L, "v1", 99L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void publish_draftWithOneStopLine_returns400() {
        PlanVersion v = version(PlanVersion.Status.DRAFT, 2L, "v2");
        when(versionRepo.findByIdForUpdate(2L)).thenReturn(Optional.of(v));
        Line line = mock(Line.class);
        when(line.getCode()).thenReturn("I");
        when(line.getId()).thenReturn(10L);
        when(lineRepo.findByVersionIdOrderByCodeAsc(2L)).thenReturn(List.of(line));

        LineStation stop1 = mock(LineStation.class);
        when(stop1.getSequenceNo()).thenReturn(1);
        when(lsRepo.findByLineIdOrderBySequenceNoAsc(10L)).thenReturn(List.of(stop1));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> svc.publish(2L, 99L));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("fewer than 2 stations"));
    }

    @Test
    void publish_draft_valid_publishesAndEvictsCache() {
        PlanVersion v = version(PlanVersion.Status.DRAFT, 2L, "v2");
        when(versionRepo.findByIdForUpdate(2L)).thenReturn(Optional.of(v));
        Line line = mock(Line.class);
        when(line.getCode()).thenReturn("I");
        when(line.getId()).thenReturn(10L);
        when(lineRepo.findByVersionIdOrderByCodeAsc(2L)).thenReturn(List.of(line));

        LineStation s1 = mock(LineStation.class);
        when(s1.getSequenceNo()).thenReturn(1);
        LineStation s2 = mock(LineStation.class);
        when(s2.getSequenceNo()).thenReturn(2);
        when(lsRepo.findByLineIdOrderBySequenceNoAsc(10L)).thenReturn(List.of(s1, s2));

        PlanVersion saved = version(PlanVersion.Status.PUBLISHED, 2L, "v2");
        when(versionRepo.save(any(PlanVersion.class))).thenReturn(saved);

        PlanVersion out = svc.publish(2L, 99L);

        assertEquals(PlanVersion.Status.PUBLISHED, out.getStatus());
        verify(cache).evict(2L);
        verify(audit).record(eq(99L), eq("PUBLISH_VERSION"), eq("plan_version"), eq(2L), eq(2L), anyString());
    }

    @Test
    void publish_alreadyPublished_returns409() {
        PlanVersion v = version(PlanVersion.Status.PUBLISHED, 2L, "v2");
        when(versionRepo.findByIdForUpdate(2L)).thenReturn(Optional.of(v));
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> svc.publish(2L, 99L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }
    
    @Test
    void assertDraft_publishedVersion_throws409() {
        PlanVersion v = version(PlanVersion.Status.PUBLISHED, 2L, "v2");
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> svc.assertDraft(v));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }
}