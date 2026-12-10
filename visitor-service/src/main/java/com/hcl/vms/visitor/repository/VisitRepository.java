package com.hcl.vms.visitor.repository;

import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.visitor.entity.VisitEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;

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

    List<VisitEntity> findByStatusOrderByScheduledStartAsc(VisitStatus status);
}
