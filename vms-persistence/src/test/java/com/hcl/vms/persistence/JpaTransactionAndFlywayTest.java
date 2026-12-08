package com.hcl.vms.persistence;

import com.hcl.vms.core.enums.UserRole;
import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.core.exception.BlacklistedVisitorException;
import com.hcl.vms.persistence.entity.AppUserEntity;
import com.hcl.vms.persistence.entity.PassEntity;
import com.hcl.vms.persistence.entity.VisitEntity;
import com.hcl.vms.persistence.repository.AppUserRepository;
import com.hcl.vms.persistence.repository.ApprovalRepository;
import com.hcl.vms.persistence.repository.BlacklistRepository;
import com.hcl.vms.persistence.repository.PassRepository;
import com.hcl.vms.persistence.repository.RoleRepository;
import com.hcl.vms.persistence.repository.VisitRepository;
import com.hcl.vms.persistence.repository.VisitorRepository;
import com.hcl.vms.persistence.service.TransactionalVisitWorkflowService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class JpaTransactionAndFlywayTest {

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private VisitorRepository visitorRepository;

    @Autowired
    private VisitRepository visitRepository;

    @Autowired
    private ApprovalRepository approvalRepository;

    @Autowired
    private PassRepository passRepository;

    @Autowired
    private BlacklistRepository blacklistRepository;

    @Autowired
    private TransactionalVisitWorkflowService workflowService;

    @Test
    void shouldLoadFlywaySeedDataAcrossAllCoreTables() {
        assertEquals(4, roleRepository.count());
        assertTrue(roleRepository.findByName(UserRole.ADMIN).isPresent());
        assertEquals(4, userRepository.count());
        assertEquals(3, visitorRepository.count());
        assertEquals(3, visitRepository.count());
        assertEquals(1, blacklistRepository.count());
    }

    @Test
    void shouldCommitAtomicApprovalAndRollbackOnBlacklistOrValidationFailure() throws Exception {
        AppUserEntity hostUser = userRepository.findByEmailIgnoreCase("host@vms.local").orElseThrow();

        // 1. Happy path: non-blacklisted visitor visit #1 commits Visit APPROVED + Approval + Pass
        PassEntity issuedPass = workflowService.approveVisitAtomically(
                1L, hostUser.getId(), "Approved for Q4 review", "hmac-sha256-test-sig");
        assertNotNull(issuedPass.getId());
        assertEquals(VisitStatus.APPROVED, visitRepository.findById(1L).orElseThrow().getStatus());
        assertEquals(1, approvalRepository.findByVisitId(1L).size());
        assertTrue(passRepository.findByVisitId(1L).isPresent());

        // 2. Checked exception rollback: blacklisted visitor visit #3 rolls back Visit & Approval flush
        assertThrows(BlacklistedVisitorException.class, () ->
                workflowService.approveVisitAtomically(3L, hostUser.getId(), "Should rollback", "sig"));

        VisitEntity rolledBackBlacklisted = visitRepository.findById(3L).orElseThrow();
        assertEquals(VisitStatus.PENDING, rolledBackBlacklisted.getStatus());
        assertTrue(approvalRepository.findByVisitId(3L).isEmpty());
        assertTrue(passRepository.findByVisitId(3L).isEmpty());

        // 3. Unchecked exception rollback: blank signature on visit #2 rolls back Visit & Approval flush
        assertThrows(IllegalArgumentException.class, () ->
                workflowService.approveVisitAtomically(2L, hostUser.getId(), "Blank sig rollback", " "));

        VisitEntity rolledBackWalkIn = visitRepository.findById(2L).orElseThrow();
        assertEquals(VisitStatus.PENDING, rolledBackWalkIn.getStatus());
        assertTrue(approvalRepository.findByVisitId(2L).isEmpty());
        assertTrue(passRepository.findByVisitId(2L).isEmpty());
    }
}
