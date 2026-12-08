package com.hcl.vms.persistence.repository;

import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.persistence.entity.VisitEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface VisitRepository extends JpaRepository<VisitEntity, Long> {

    List<VisitEntity> findByStatusOrderByScheduledStartAsc(VisitStatus status);

    @Query("""
            SELECT v FROM VisitEntity v
            JOIN FETCH v.visitor vis
            JOIN FETCH v.host h
            WHERE v.status = :status AND v.scheduledEnd < :referenceTime
            """)
    List<VisitEntity> findOverdueCheckedInVisits(
            @Param("status") VisitStatus status,
            @Param("referenceTime") LocalDateTime referenceTime);
}
