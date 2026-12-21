package com.metro.metro_planner.service;

import com.metro.metro_planner.graph.CachedGraph;
import com.metro.metro_planner.repository.LineRepository;
import com.metro.metro_planner.repository.LineStationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MetroGraphCacheServiceCacheTest {

    @Configuration
    @EnableCaching
    static class TestConfig {
        @Bean CacheManager cacheManager() { return new ConcurrentMapCacheManager("metroGraph"); }
        @Bean LineRepository lineRepository() { return mock(LineRepository.class); }
        @Bean LineStationRepository lineStationRepository() { return mock(LineStationRepository.class); }
        @Bean MetroGraphCacheService cacheService(LineRepository lr, LineStationRepository lsr) {
            return new MetroGraphCacheService(lr, lsr);
        }
    }

    private AnnotationConfigApplicationContext ctx;

    @BeforeEach
    void setUp() {
        ctx = new AnnotationConfigApplicationContext(TestConfig.class);
    }

    @AfterEach
    void tearDown() {
        ctx.close();
    }

    @Test
    void secondCallHitsCache_noSecondDbCall() {
        LineRepository lr = ctx.getBean(LineRepository.class);
        LineStationRepository lsr = ctx.getBean(LineStationRepository.class);
        MetroGraphCacheService svc = ctx.getBean(MetroGraphCacheService.class);

        when(lr.findByVersionIdOrderByCodeAsc(1L)).thenReturn(List.of());

        CachedGraph g1 = svc.getGraph(1L);
        CachedGraph g2 = svc.getGraph(1L);

        assertSame(g1, g2);
        verify(lr, times(1)).findByVersionIdOrderByCodeAsc(1L);
        verifyNoInteractions(lsr);
    }
}