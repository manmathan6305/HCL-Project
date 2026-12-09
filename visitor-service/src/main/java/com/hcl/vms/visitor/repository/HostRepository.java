package com.hcl.vms.visitor.repository;

import com.hcl.vms.visitor.entity.HostEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface HostRepository extends JpaRepository<HostEntity, Long> {
    Optional<HostEntity> findByAuthUserId(Long authUserId);
    Optional<HostEntity> findByEmployeeCode(String employeeCode);
}
