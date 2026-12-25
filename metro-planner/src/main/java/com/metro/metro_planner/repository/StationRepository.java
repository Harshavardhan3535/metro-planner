package com.metro.metro_planner.repository;
import com.metro.metro_planner.domain.Station;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Optional;
public interface StationRepository extends JpaRepository<Station, Long> {
    Optional<Station> findByCityIdAndNormalizedName(Long cityId, String normalizedName);
    @Query("""
            select distinct s from Station s
            left join StationAlias sa on sa.station.id = s.id
            join LineStation ls on ls.station.id = s.id
            join ls.line l
            where l.version.id = :versionId
              and (cast(:q as string) is null
                   or lower(s.canonicalName) like lower(concat('%', cast(:q as string), '%'))
                   or lower(sa.aliasName) like lower(concat('%', cast(:q as string), '%')))
            """)
    Page<Station> searchByVersion(@Param("versionId") Long versionId,
                                  @Param("q") String q,
                                  Pageable pageable);
    boolean existsByCityIdAndNormalizedName(Long cityId, String normalizedName);
}