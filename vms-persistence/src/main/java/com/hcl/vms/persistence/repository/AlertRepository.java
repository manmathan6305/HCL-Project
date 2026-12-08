package com.hcl.vms.persistence.repository;

import com.hcl.vms.persistence.entity.AlertEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlertRepository extends JpaRepository<AlertEntity, Long> {
    List<AlertEntity> findByStatusOrderByTriggeredAtDesc(String status);
}
