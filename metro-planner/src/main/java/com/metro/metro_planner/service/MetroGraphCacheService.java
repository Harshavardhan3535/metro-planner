package com.metro.metro_planner.service;

import com.metro.metro_planner.domain.Line;
import com.metro.metro_planner.domain.LineStation;
import com.metro.metro_planner.graph.*;
import com.metro.metro_planner.repository.LineRepository;
import com.metro.metro_planner.repository.LineStationRepository;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class MetroGraphCacheService {

    private final LineRepository lineRepo;
    private final LineStationRepository lineStationRepo;

    public MetroGraphCacheService(LineRepository lineRepo, LineStationRepository lineStationRepo) {
        this.lineRepo = lineRepo;
        this.lineStationRepo = lineStationRepo;
    }

    @Cacheable(cacheNames = "metroGraph", key = "#versionId")
    public CachedGraph getGraph(Long versionId) {
        List<Line> lines = lineRepo.findByVersionIdOrderByCodeAsc(versionId);
        Map<String, List<MetroGraphBuilder.StopRef>> byCode = new LinkedHashMap<>();
        for (Line l : lines) {
            List<LineStation> stops = lineStationRepo.findByLineIdOrderBySequenceNoAsc(l.getId());
            List<MetroGraphBuilder.StopRef> refs = new ArrayList<>(stops.size());
            for (LineStation ls : stops) {
                refs.add(new MetroGraphBuilder.StopRef(
                        ls.getStation().getId(),
                        ls.getStation().getCanonicalName(),
                        ls.getSequenceNo()));
            }
            if (byCode.put(l.getCode(), refs) != null) {
                throw new IllegalStateException("Duplicate line code in version " + versionId + ": " + l.getCode());
            }
        }
        MetroGraphBuilder.BuildResult r = new MetroGraphBuilder().build(byCode);
        return new CachedGraph(r.graph(), r.nodesByStationId());
    }

    @CacheEvict(cacheNames = "metroGraph", key = "#versionId")
    public void evict(Long versionId) {
        // @CacheEvict handles removal; body is intentionally empty
        // manual evict if needed (publish flow will call this via @CacheEvict bean)
    }
}