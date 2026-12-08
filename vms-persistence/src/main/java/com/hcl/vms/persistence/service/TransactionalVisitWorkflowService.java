package com.hcl.vms.persistence.service;

import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.core.exception.BlacklistedVisitorException;
import com.hcl.vms.core.exception.ResourceNotFoundException;
import com.hcl.vms.persistence.entity.AppUserEntity;
import com.hcl.vms.persistence.entity.ApprovalEntity;
import com.hcl.vms.persistence.entity.BlacklistEntity;
import com.hcl.vms.persistence.entity.PassEntity;
import com.hcl.vms.persistence.entity.VisitEntity;
import com.hcl.vms.persistence.entity.VisitorEntity;
import com.hcl.vms.persistence.repository.AppUserRepository;
import com.hcl.vms.persistence.repository.ApprovalRepository;
import com.hcl.vms.persistence.repository.BlacklistRepository;
import com.hcl.vms.persistence.repository.PassRepository;
import com.hcl.vms.persistence.repository.VisitRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Demonstrates ACID transactional boundaries across multiple JPA repositories,
 * including rollback on checked exceptions ({@code rollbackFor = Exception.class}).
 */
@Service
public class TransactionalVisitWorkflowService {

    private final VisitRepository visitRepository;
    private final AppUserRepository userRepository;
    private final ApprovalRepository approvalRepository;
    private final BlacklistRepository blacklistRepository;
    private final PassRepository passRepository;

    public TransactionalVisitWorkflowService(
            VisitRepository visitRepository,
            AppUserRepository userRepository,
            ApprovalRepository approvalRepository,
            BlacklistRepository blacklistRepository,
            PassRepository passRepository) {
        this.visitRepository = visitRepository;
        this.userRepository = userRepository;
        this.approvalRepository = approvalRepository;
        this.blacklistRepository = blacklistRepository;
        this.passRepository = passRepository;
    }

    /**
     * Atomically updates visit status, inserts an approval audit record, and issues a pass.
     *
     * <p>If a blacklist match is detected or {@code passSignature} is blank (causing an exception after
     * modifying {@link VisitEntity} and saving {@link ApprovalEntity}), Spring rolls back ALL database writes.
     */
    @Transactional(rollbackFor = Exception.class)
    public PassEntity approveVisitAtomically(
            Long visitId,
            Long approverUserId,
            String remarks,
            String passSignature) throws BlacklistedVisitorException {

        VisitEntity visit = visitRepository.findById(visitId)
                .orElseThrow(() -> new ResourceNotFoundException("Visit", visitId));
        AppUserEntity approver = userRepository.findById(approverUserId)
                .orElseThrow(() -> new ResourceNotFoundException("AppUser", approverUserId));

        VisitorEntity visitor = visit.getVisitor();

        // Step 1: Update visit status and record approval attempt in persistence context
        visit.setStatus(VisitStatus.APPROVED);
        visitRepository.saveAndFlush(visit);

        ApprovalEntity approval = new ApprovalEntity();
        approval.setVisit(visit);
        approval.setApproverUser(approver);
        approval.setDecision("APPROVED");
        approval.setBlacklistChecked(true);
        approval.setRemarks(remarks);
        approvalRepository.saveAndFlush(approval);

        // Step 2: Check blacklist AFTER tentative flush — throwing BlacklistedVisitorException rolls back Step 1!
        List<BlacklistEntity> matches = blacklistRepository.findActiveMatches(
                visitor.getEmail(), visitor.getPhone(), visitor.getGovIdNumber());
        if (visitor.isBlacklisted() || !matches.isEmpty()) {
            throw new BlacklistedVisitorException(visitor.getId(), "Active blacklist record found during approval");
        }

        // Step 3: Validate pass signature; RuntimeException also rolls back Step 1 & Step 2
        if (passSignature == null || passSignature.isBlank()) {
            throw new IllegalArgumentException("Pass signature must not be blank");
        }

        String passCode = "VMS-PASS-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        PassEntity pass = new PassEntity();
        pass.setVisit(visit);
        pass.setPassCode(passCode);
        pass.setQrPayload("visit=" + visit.getId() + "|visitor=" + visitor.getId() + "|code=" + passCode);
        pass.setHmacSignature(passSignature);
        pass.setStatus("ACTIVE");
        pass.setValidFrom(visit.getScheduledStart());
        pass.setValidUntil(visit.getScheduledEnd());
        return passRepository.save(pass);
    }
}
