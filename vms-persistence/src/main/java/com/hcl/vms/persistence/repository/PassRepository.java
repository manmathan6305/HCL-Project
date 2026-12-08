package com.hcl.vms.persistence.repository;

import com.hcl.vms.persistence.entity.PassEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PassRepository extends JpaRepository<PassEntity, Long> {
    Optional<PassEntity> findByPassCode(String passCode);
    Optional<PassEntity> findByVisitId(Long visitId);
}
