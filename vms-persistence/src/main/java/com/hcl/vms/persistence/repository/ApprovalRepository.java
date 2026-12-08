package com.hcl.vms.persistence.repository;

import com.hcl.vms.persistence.entity.ApprovalEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApprovalRepository extends JpaRepository<ApprovalEntity, Long> {
    List<ApprovalEntity> findByVisitId(Long visitId);
}
