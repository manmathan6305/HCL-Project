package com.hcl.vms.persistence.repository;

import com.hcl.vms.core.enums.UserRole;
import com.hcl.vms.persistence.entity.RoleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<RoleEntity, Long> {
    Optional<RoleEntity> findByName(UserRole name);
}
