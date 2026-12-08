package com.hcl.vms.persistence.repository;

import com.hcl.vms.persistence.entity.BlacklistEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BlacklistRepository extends JpaRepository<BlacklistEntity, Long> {

    @Query("""
            SELECT b FROM BlacklistEntity b
            WHERE b.active = TRUE
              AND (LOWER(b.email) = LOWER(:email)
                   OR b.phone = :phone
                   OR b.govIdNumber = :govId)
            """)
    List<BlacklistEntity> findActiveMatches(
            @Param("email") String email,
            @Param("phone") String phone,
            @Param("govId") String govId);
}
