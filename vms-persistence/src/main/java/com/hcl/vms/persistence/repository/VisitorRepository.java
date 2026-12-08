package com.hcl.vms.persistence.repository;

import com.hcl.vms.persistence.entity.VisitorEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VisitorRepository extends JpaRepository<VisitorEntity, Long> {
    Optional<VisitorEntity> findByEmailIgnoreCase(String email);
}
