package com.metro.metro_planner.service;

import com.metro.metro_planner.domain.City;
import com.metro.metro_planner.domain.Line;
import com.metro.metro_planner.domain.LineStation;
import com.metro.metro_planner.domain.PlanVersion;
import com.metro.metro_planner.domain.Station;
import com.metro.metro_planner.repository.LineRepository;
import com.metro.metro_planner.repository.LineStationRepository;
import com.metro.metro_planner.repository.PlanVersionRepository;
import com.metro.metro_planner.web.dto.VersionCompareDto;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class VersionCompareServiceTest {

    private final PlanVersionRepository versionRepo = mock(PlanVersionRepository.class);
    private final LineRepository lineRepo = mock(LineRepository.class);
    private final LineStationRepository lsRepo = mock(LineStationRepository.class);

    private final VersionCompareService svc = new VersionCompareService(versionRepo, lineRepo, lsRepo);

    private PlanVersion version(long id, long cityId, String label) {
        City c = mock(City.class);
        doReturn(cityId).when(c).getId();
        PlanVersion v = mock(PlanVersion.class);
        doReturn(id).when(v).getId();
        doReturn(label).when(v).getLabel();
        doReturn(PlanVersion.Status.PUBLISHED).when(v).getStatus();
        doReturn(PlanVersion.Origin.OFFICIAL).when(v).getOrigin();
        doReturn(c).when(v).getCity();
        return v;
    }

    private Line line(long id, String code, String name, String length) {
        Line l = mock(Line.class);
        doReturn(id).when(l).getId();
        doReturn(code).when(l).getCode();
        doReturn(name).when(l).getName();
        if (length != null) doReturn(new BigDecimal(length)).when(l).getLengthKm();
        return l;
    }

    private LineStation stop(long id, Station s, int seq) {
        LineStation ls = mock(LineStation.class);
        doReturn(id).when(ls).getId();
        doReturn(s).when(ls).getStation();
        doReturn(seq).when(ls).getSequenceNo();
        return ls;
    }

    private Station station(long id, String name) {
        Station s = mock(Station.class);
        doReturn(id).when(s).getId();
        doReturn(name).when(s).getCanonicalName();
        doReturn(name.toLowerCase()).when(s).getNormalizedName();
        return s;
    }

    @Test
    void linesAdded_removed_modified() {
        PlanVersion base = version(1L, 1L, "v1");
        PlanVersion target = version(2L, 1L, "v2");
        when(versionRepo.findById(1L)).thenReturn(Optional.of(base));
        when(versionRepo.findById(2L)).thenReturn(Optional.of(target));

        Line baseLineI = line(10L, "I", "Line I", "34.4");
        Line targetLineI = line(11L, "I", "Line I", "34.4");
        Line targetLineV = line(12L, "V", "New Line V", "5.0");
        Line baseLineX = line(13L, "X", "Old Line X", "2.0");

        when(lineRepo.findByVersionIdOrderByCodeAsc(1L)).thenReturn(List.of(baseLineI, baseLineX));
        when(lineRepo.findByVersionIdOrderByCodeAsc(2L)).thenReturn(List.of(targetLineI, targetLineV));
        when(lsRepo.findByLineIdOrderBySequenceNoAsc(anyLong())).thenReturn(List.of());

        VersionCompareDto dto = svc.compare(1L, 2L);

        assertEquals(1, dto.linesAdded().size());
        assertEquals("V", dto.linesAdded().get(0).code());
        assertEquals(1, dto.linesRemoved().size());
        assertEquals("X", dto.linesRemoved().get(0).code());
        assertEquals(0, dto.linesModified().size());
    }

    @Test
    void stationAdded_and_moved() {
        PlanVersion base = version(1L, 1L, "v1");
        PlanVersion target = version(2L, 1L, "v2");
        when(versionRepo.findById(1L)).thenReturn(Optional.of(base));
        when(versionRepo.findById(2L)).thenReturn(Optional.of(target));

        Line baseLineI = line(10L, "I", "Line I", "34.4");
        Line targetLineI = line(11L, "I", "Line I", "34.4");
        when(lineRepo.findByVersionIdOrderByCodeAsc(1L)).thenReturn(List.of(baseLineI));
        when(lineRepo.findByVersionIdOrderByCodeAsc(2L)).thenReturn(List.of(targetLineI));

        Station sA = station(1L, "Alpha");
        Station sB = station(2L, "Beta");
        Station sNew = station(3L, "NewStation");

        LineStation baseS1 = stop(1L, sA, 1);
        LineStation baseS2 = stop(2L, sB, 2);
        LineStation targetS1 = stop(1L, sA, 1);
        LineStation targetNew = stop(3L, sNew, 2);
        LineStation targetS2 = stop(2L, sB, 3);

        when(lsRepo.findByLineIdOrderBySequenceNoAsc(10L))
                .thenReturn(List.of(baseS1, baseS2));
        when(lsRepo.findByLineIdOrderBySequenceNoAsc(11L))
                .thenReturn(List.of(targetS1, targetNew, targetS2));

        VersionCompareDto dto = svc.compare(1L, 2L);

        assertEquals(1, dto.stationsAdded().size());
        assertEquals("newstation", dto.stationsAdded().get(0).normalizedName());
        assertEquals(0, dto.stationsRemoved().size());
        assertEquals(1, dto.stationsMoved().size());
        var move = dto.stationsMoved().get(0);
        assertEquals("beta", move.canonicalName().toLowerCase());
        assertEquals(2, move.baseSequence());
        assertEquals(3, move.targetSequence());
    }

    @Test
    void differentCities_returns400() {
        PlanVersion base = version(1L, 1L, "v1");
        PlanVersion target = version(2L, 2L, "v2");
        when(versionRepo.findById(1L)).thenReturn(Optional.of(base));
        when(versionRepo.findById(2L)).thenReturn(Optional.of(target));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> svc.compare(1L, 2L));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void unknownBase_returns404() {
        when(versionRepo.findById(1L)).thenReturn(Optional.empty());
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> svc.compare(1L, 2L));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void identicalVersions_noChanges() {
        PlanVersion base = version(1L, 1L, "v1");
        PlanVersion target = version(2L, 1L, "v2");
        when(versionRepo.findById(1L)).thenReturn(Optional.of(base));
        when(versionRepo.findById(2L)).thenReturn(Optional.of(target));

        Line l1 = line(10L, "I", "Line I", "34.4");
        Line l2 = line(11L, "I", "Line I", "34.4");
        when(lineRepo.findByVersionIdOrderByCodeAsc(1L)).thenReturn(List.of(l1));
        when(lineRepo.findByVersionIdOrderByCodeAsc(2L)).thenReturn(List.of(l2));

        Station s = station(1L, "Alpha");
        LineStation ls10 = stop(1L, s, 1);
        LineStation ls11 = stop(1L, s, 1);
        when(lsRepo.findByLineIdOrderBySequenceNoAsc(10L)).thenReturn(List.of(ls10));
        when(lsRepo.findByLineIdOrderBySequenceNoAsc(11L)).thenReturn(List.of(ls11));

        VersionCompareDto dto = svc.compare(1L, 2L);
        assertTrue(dto.linesAdded().isEmpty());
        assertTrue(dto.linesRemoved().isEmpty());
        assertTrue(dto.linesModified().isEmpty());
        assertTrue(dto.stationsAdded().isEmpty());
        assertTrue(dto.stationsRemoved().isEmpty());
        assertTrue(dto.stationsMoved().isEmpty());
    }
    @Test
    void compare_draft_returns403() {
        PlanVersion base = version(1L, 1L, "v1");
        PlanVersion target = version(2L, 1L, "v2");
        when(versionRepo.findById(1L)).thenReturn(Optional.of(base));
        when(versionRepo.findById(2L)).thenReturn(Optional.of(target));
        doReturn(PlanVersion.Status.DRAFT).when(target).getStatus();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> svc.compare(1L, 2L));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }
}