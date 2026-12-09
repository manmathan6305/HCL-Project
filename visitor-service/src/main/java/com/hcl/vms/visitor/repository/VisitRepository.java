package com.hcl.vms.visitor.repository;

import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.visitor.entity.VisitEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface VisitRepository extends JpaRepository<VisitEntity, Long> {

    @Query("""
            SELECT v FROM VisitEntity v
            JOIN FETCH v.visitor
            JOIN FETCH v.host
            ORDER BY v.scheduledStart DESC
            """)
    List<VisitEntity> findAllWithDetails();

    List<VisitEntity> findByStatusOrderByScheduledStartAsc(VisitStatus status);
}
