package com.hcl.vms.visitor.repository;

import com.hcl.vms.visitor.entity.VisitorEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VisitorRepository extends JpaRepository<VisitorEntity, Long> {
    Optional<VisitorEntity> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
}
