package com.hcl.vms.visitor.repository;

import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.visitor.entity.VisitEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface VisitRepository extends JpaRepository<VisitEntity, Long> {

    @Query("""
            SELECT v FROM VisitEntity v
            JOIN FETCH v.visitor
            JOIN FETCH v.host
            ORDER BY v.scheduledStart DESC
            """)
    List<VisitEntity> findAllWithDetails();

    @Query("""
            SELECT v FROM VisitEntity v
            JOIN FETCH v.visitor
            JOIN FETCH v.host
            WHERE v.id = :id
            """)
    Optional<VisitEntity> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT COUNT(v) > 0 FROM VisitEntity v
            WHERE v.visitor.id = :visitorId
              AND (:excludeVisitId IS NULL OR v.id <> :excludeVisitId)
              AND v.status IN :activeStatuses
              AND v.scheduledStart < :scheduledEnd
              AND :scheduledStart < v.scheduledEnd
            """)
    boolean existsOverlappingActiveVisit(
            @Param("visitorId") Long visitorId,
            @Param("activeStatuses") Collection<VisitStatus> activeStatuses,
            @Param("scheduledStart") LocalDateTime scheduledStart,
            @Param("scheduledEnd") LocalDateTime scheduledEnd,
            @Param("excludeVisitId") Long excludeVisitId);

    List<VisitEntity> findByStatusOrderByScheduledStartAsc(VisitStatus status);
}
