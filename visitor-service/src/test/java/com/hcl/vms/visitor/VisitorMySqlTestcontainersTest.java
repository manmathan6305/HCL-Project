package com.hcl.vms.visitor;

import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.visitor.dto.PreRegisterVisitRequest;
import com.hcl.vms.visitor.dto.VisitDecisionRequest;
import com.hcl.vms.visitor.dto.VisitSummaryResponse;
import com.hcl.vms.visitor.entity.HostEntity;
import com.hcl.vms.visitor.entity.VisitorEntity;
import com.hcl.vms.visitor.repository.HostRepository;
import com.hcl.vms.visitor.repository.VisitorRepository;
import com.hcl.vms.visitor.service.VisitManagementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies Flyway V1/V2 migrations, Hibernate MySQL schema validation,
 * and end-to-end FR1/FR3 visit persistence against a real MySQL 8.0 container.
 */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@TestPropertySource(properties = {
        "vms.jwt.secret=test-only-synthetic-jwt-signing-key-32bytes-minimum-2026"
})
@Transactional
class VisitorMySqlTestcontainersTest {

    @Container
    @ServiceConnection
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0.36");

    @Autowired
    private VisitManagementService visitManagementService;

    @Autowired
    private VisitorRepository visitorRepository;

    @Autowired
    private HostRepository hostRepository;

    @Test
    void shouldRunFlywayMigrationsAndPersistVisitLifecycleOnMySql() throws Exception {
        assertTrue(mysql.isRunning());

        VisitorEntity visitor = visitorRepository.findByEmailIgnoreCase("arjun.mehta@vendor.com")
                .orElseThrow();
        HostEntity host = hostRepository.findByEmployeeCode("EMP-103")
                .orElseThrow();

        LocalDateTime start = LocalDateTime.now().plusDays(1).withNano(0);
        LocalDateTime end = start.plusHours(2);

        VisitSummaryResponse preRegistered = visitManagementService.preRegisterVisit(
                new PreRegisterVisitRequest(
                        visitor.getId(),
                        host.getId(),
                        "MySQL Testcontainers Audit",
                        start,
                        end));

        assertNotNull(preRegistered.id());
        assertEquals(VisitStatus.PENDING, preRegistered.status());

        VisitSummaryResponse approved = visitManagementService.approveVisit(
                preRegistered.id(),
                new VisitDecisionRequest(host.getAuthUserId(), "Verified in MySQL container"));

        assertEquals(VisitStatus.APPROVED, approved.status());
        assertEquals(1, visitManagementService.getApprovalsForVisit(preRegistered.id()).size());
    }
}
