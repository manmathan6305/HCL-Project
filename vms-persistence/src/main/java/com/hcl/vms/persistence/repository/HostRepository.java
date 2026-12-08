package com.hcl.vms.persistence.repository;

import com.hcl.vms.persistence.entity.HostEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface HostRepository extends JpaRepository<HostEntity, Long> {
    Optional<HostEntity> findByEmployeeCode(String employeeCode);
}
