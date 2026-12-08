package com.hcl.vms.persistence.repository;

import com.hcl.vms.persistence.entity.GateLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GateLogRepository extends JpaRepository<GateLogEntity, Long> {
    List<GateLogEntity> findByVisitIdOrderByScannedAtDesc(Long visitId);
}
