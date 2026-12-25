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
            join LineStation ls on ls.station.id = s.id
            join ls.line l
            where l.version.id = :versionId
            """)
    Page<Station> searchByVersionNoFilter(@Param("versionId") Long versionId, Pageable pageable);

    @Query("""
            select distinct s from Station s
            left join StationAlias sa on sa.station.id = s.id
            join LineStation ls on ls.station.id = s.id
            join ls.line l
            where l.version.id = :versionId
              and (lower(s.canonicalName) like lower(concat('%', :q, '%'))
                   or lower(sa.aliasName) like lower(concat('%', :q, '%')))
            """)
    Page<Station> searchByVersionWithFilter(@Param("versionId") Long versionId,
                                            @Param("q") String q,
                                            Pageable pageable);
    boolean existsByCityIdAndNormalizedName(Long cityId, String normalizedName);
}