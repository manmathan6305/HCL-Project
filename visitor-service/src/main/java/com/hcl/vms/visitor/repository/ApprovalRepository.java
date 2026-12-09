package com.hcl.vms.visitor.repository;

import com.hcl.vms.visitor.entity.ApprovalEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApprovalRepository extends JpaRepository<ApprovalEntity, Long> {
    List<ApprovalEntity> findByVisitIdOrderByDecidedAtDesc(Long visitId);
}
