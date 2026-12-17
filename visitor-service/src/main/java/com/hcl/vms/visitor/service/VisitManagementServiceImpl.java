package com.hcl.vms.visitor.service;

import com.hcl.vms.core.enums.UserRole;
import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.core.enums.VisitType;
import com.hcl.vms.core.exception.BlacklistedVisitorException;
import com.hcl.vms.core.exception.InvalidVisitRequestException;
import com.hcl.vms.core.exception.ResourceNotFoundException;
import com.hcl.vms.core.exception.UnauthorizedOperationException;
import com.hcl.vms.visitor.dto.ApprovalResponse;
import com.hcl.vms.visitor.dto.PreRegisterVisitRequest;
import com.hcl.vms.visitor.dto.RescheduleVisitRequest;
import com.hcl.vms.visitor.dto.VisitDecisionRequest;
import com.hcl.vms.visitor.dto.VisitSummaryResponse;
import com.hcl.vms.visitor.dto.VisitorSelfVisitRequest;
import com.hcl.vms.visitor.dto.WalkInVisitRequest;
import com.hcl.vms.visitor.entity.ApprovalEntity;
import com.hcl.vms.visitor.entity.HostEntity;
import com.hcl.vms.visitor.entity.VisitEntity;
import com.hcl.vms.visitor.entity.VisitorEntity;
import com.hcl.vms.visitor.repository.ApprovalRepository;
import com.hcl.vms.visitor.repository.HostRepository;
import com.hcl.vms.visitor.repository.VisitRepository;
import com.hcl.vms.visitor.repository.VisitorRepository;
import com.hcl.vms.visitor.security.VmsAuthenticatedUser;
import com.hcl.vms.visitor.service.strategy.VisitApprovalStrategyResolver;
import com.hcl.vms.visitor.validation.VisitBusinessValidator;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class VisitManagementServiceImpl implements VisitManagementService {

    private final VisitRepository visitRepository;
    private final VisitorRepository visitorRepository;
    private final HostRepository hostRepository;
    private final ApprovalRepository approvalRepository;
    private final VisitBusinessValidator businessValidator;
    private final VisitApprovalStrategyResolver approvalStrategyResolver;

    public VisitManagementServiceImpl(
            VisitRepository visitRepository,
            VisitorRepository visitorRepository,
            HostRepository hostRepository,
            ApprovalRepository approvalRepository,
            VisitBusinessValidator businessValidator,
            VisitApprovalStrategyResolver approvalStrategyResolver) {
        this.visitRepository = visitRepository;
        this.visitorRepository = visitorRepository;
        this.hostRepository = hostRepository;
        this.approvalRepository = approvalRepository;
        this.businessValidator = businessValidator;
        this.approvalStrategyResolver = approvalStrategyResolver;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public VisitSummaryResponse preRegisterVisit(PreRegisterVisitRequest request)
            throws InvalidVisitRequestException {
        HostEntity host = hostRepository.findById(request.hostId())
                .orElseThrow(() -> new ResourceNotFoundException("Host", request.hostId()));
        assertHostOwnershipIfHostRole(host);
        return createVisit(
                request.visitorId(),
                host,
                host.getAuthUserId(),
                VisitType.PRE_REGISTERED,
                request.purpose(),
                request.scheduledStart(),
                request.scheduledEnd());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public VisitSummaryResponse registerWalkInVisit(WalkInVisitRequest request)
            throws InvalidVisitRequestException {
        HostEntity host = hostRepository.findById(request.hostId())
                .orElseThrow(() -> new ResourceNotFoundException("Host", request.hostId()));
        return createVisit(
                request.visitorId(),
                host,
                resolveActorUserId(request.securityUserId()),
                VisitType.WALK_IN,
                request.purpose(),
                request.scheduledStart(),
                request.scheduledEnd());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public VisitSummaryResponse submitVisitorRequest(VisitorSelfVisitRequest request)
            throws InvalidVisitRequestException {
        HostEntity host = hostRepository.findById(request.hostId())
                .orElseThrow(() -> new ResourceNotFoundException("Host", request.hostId()));
        return createVisit(
                request.visitorId(),
                host,
                resolveActorUserId(request.creatorUserId()),
                VisitType.PRE_REGISTERED,
                request.purpose(),
                request.scheduledStart(),
                request.scheduledEnd());
    }

    @Override
    public List<VisitSummaryResponse> listVisits(VisitStatus status, Long hostId, Long visitorId) {
        Optional<VmsAuthenticatedUser> caller = currentAuthenticatedUser();
        return visitRepository.findAllWithDetails().stream()
                .filter(v -> status == null || v.getStatus() == status)
                .filter(v -> hostId == null || v.getHost().getId().equals(hostId))
                .filter(v -> visitorId == null || v.getVisitor().getId().equals(visitorId))
                .filter(v -> caller.map(u -> isVisibleToUser(v, u)).orElse(true))
                .map(this::toSummaryResponse)
                .toList();
    }

    @Override
    public VisitSummaryResponse getVisitById(Long visitId) {
        VisitEntity visit = visitRepository.findByIdWithDetails(visitId)
                .orElseThrow(() -> new ResourceNotFoundException("Visit", visitId));
        assertCanViewOrCancelVisit(visit);
        return toSummaryResponse(visit);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public VisitSummaryResponse rescheduleVisit(Long visitId, RescheduleVisitRequest request)
            throws InvalidVisitRequestException {
        VisitEntity visit = visitRepository.findByIdWithDetails(visitId)
                .orElseThrow(() -> new ResourceNotFoundException("Visit", visitId));
        assertHostOwnershipIfHostRole(visit.getHost());
        if (visit.getStatus() != VisitStatus.PENDING) {
            throw new IllegalStateException("Only PENDING visits can be rescheduled");
        }
        validateScheduleWindow(request.scheduledStart(), request.scheduledEnd());
        businessValidator.validateNoOverlappingActiveVisit(
                visit.getVisitor().getId(), request.scheduledStart(), request.scheduledEnd(), visitId);
        visit.setScheduledStart(request.scheduledStart());
        visit.setScheduledEnd(request.scheduledEnd());
        return toSummaryResponse(visitRepository.save(visit));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public VisitSummaryResponse approveVisit(Long visitId, VisitDecisionRequest request)
            throws BlacklistedVisitorException {
        VisitEntity visit = visitRepository.findByIdWithDetails(visitId)
                .orElseThrow(() -> new ResourceNotFoundException("Visit", visitId));
        assertHostOwnershipIfHostRole(visit.getHost());
        approvalStrategyResolver.resolve(visit.getVisitType()).validateApproval(visit, request);
        return recordDecision(visit, VisitStatus.APPROVED, "APPROVED", request);
    }

    @Override
    @Transactional
    public VisitSummaryResponse rejectVisit(Long visitId, VisitDecisionRequest request) {
        VisitEntity visit = visitRepository.findByIdWithDetails(visitId)
                .orElseThrow(() -> new ResourceNotFoundException("Visit", visitId));
        assertHostOwnershipIfHostRole(visit.getHost());
        return recordDecision(visit, VisitStatus.REJECTED, "REJECTED", request);
    }

    @Override
    @Transactional
    public VisitSummaryResponse cancelVisit(Long visitId) {
        VisitEntity visit = visitRepository.findByIdWithDetails(visitId)
                .orElseThrow(() -> new ResourceNotFoundException("Visit", visitId));
        assertCanViewOrCancelVisit(visit);
        if (!visit.getStatus().canTransitionTo(VisitStatus.CANCELLED)) {
            throw new IllegalStateException("Cannot cancel visit in status: " + visit.getStatus());
        }
        visit.setStatus(VisitStatus.CANCELLED);
        return toSummaryResponse(visitRepository.save(visit));
    }

    @Override
    public List<ApprovalResponse> getApprovalsForVisit(Long visitId) {
        VisitEntity visit = visitRepository.findByIdWithDetails(visitId)
                .orElseThrow(() -> new ResourceNotFoundException("Visit", visitId));
        assertCanViewOrCancelVisit(visit);
        return approvalRepository.findByVisitIdOrderByDecidedAtDesc(visitId).stream()
                .map(a -> new ApprovalResponse(
                        a.getId(),
                        a.getVisit().getId(),
                        a.getApproverUserId(),
                        a.getDecision(),
                        a.isBlacklistChecked(),
                        a.getRemarks(),
                        a.getDecidedAt()))
                .toList();
    }

    private VisitSummaryResponse createVisit(
            Long visitorId,
            HostEntity host,
            Long createdByUserId,
            VisitType visitType,
            String purpose,
            LocalDateTime scheduledStart,
            LocalDateTime scheduledEnd) throws InvalidVisitRequestException {
        businessValidator.validateHostAvailable(host);
        VisitorEntity visitor = visitorRepository.findById(visitorId)
                .orElseThrow(() -> new ResourceNotFoundException("Visitor", visitorId));
        validateScheduleWindow(scheduledStart, scheduledEnd);
        businessValidator.validateNoOverlappingActiveVisit(visitorId, scheduledStart, scheduledEnd, null);

        VisitEntity visit = new VisitEntity();
        visit.setVisitor(visitor);
        visit.setHost(host);
        visit.setCreatedByUserId(createdByUserId);
        visit.setVisitType(visitType);
        visit.setStatus(VisitStatus.PENDING);
        visit.setPurpose(purpose.trim());
        visit.setScheduledStart(scheduledStart);
        visit.setScheduledEnd(scheduledEnd);

        return toSummaryResponse(visitRepository.save(visit));
    }

    private VisitSummaryResponse recordDecision(
            VisitEntity visit,
            VisitStatus nextStatus,
            String decisionLabel,
            VisitDecisionRequest request) {
        if (!visit.getStatus().canTransitionTo(nextStatus)) {
            throw new IllegalStateException(
                    "Invalid visit transition from " + visit.getStatus() + " to " + nextStatus);
        }
        visit.setStatus(nextStatus);
        VisitEntity savedVisit = visitRepository.save(visit);

        ApprovalEntity approval = new ApprovalEntity();
        approval.setVisit(savedVisit);
        approval.setApproverUserId(resolveActorUserId(request.approverUserId()));
        approval.setDecision(decisionLabel);
        approval.setBlacklistChecked(true);
        approval.setRemarks(request.remarks());
        approvalRepository.save(approval);

        return toSummaryResponse(savedVisit);
    }

    private void validateScheduleWindow(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null || !end.isAfter(start)) {
            throw new IllegalArgumentException("scheduledEnd must be strictly after scheduledStart");
        }
    }

    private Optional<VmsAuthenticatedUser> currentAuthenticatedUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof VmsAuthenticatedUser user) {
            return Optional.of(user);
        }
        return Optional.empty();
    }

    private Long resolveActorUserId(Long fallbackUserId) {
        return currentAuthenticatedUser()
                .filter(caller -> caller.role() != UserRole.ADMIN)
                .map(VmsAuthenticatedUser::userId)
                .orElse(fallbackUserId);
    }

    private void assertHostOwnershipIfHostRole(HostEntity host) {
        currentAuthenticatedUser().ifPresent(caller -> {
            if (caller.role() == UserRole.HOST && !host.getAuthUserId().equals(caller.userId())) {
                throw new UnauthorizedOperationException(
                        "IDOR blocked: Host #" + caller.userId() + " cannot act for host #" + host.getAuthUserId());
            }
        });
    }

    private void assertCanViewOrCancelVisit(VisitEntity visit) {
        currentAuthenticatedUser().ifPresent(caller -> {
            if (!isVisibleToUser(visit, caller)) {
                throw new UnauthorizedOperationException(
                        "IDOR blocked: User #" + caller.userId() + " cannot access visit #" + visit.getId());
            }
        });
    }

    private boolean isVisibleToUser(VisitEntity visit, VmsAuthenticatedUser caller) {
        return switch (caller.role()) {
            case ADMIN, SECURITY -> true;
            case HOST -> visit.getHost().getAuthUserId().equals(caller.userId());
            case VISITOR -> visit.getCreatedByUserId().equals(caller.userId());
        };
    }

    private VisitSummaryResponse toSummaryResponse(VisitEntity visit) {
        return new VisitSummaryResponse(
                visit.getId(),
                visit.getVisitor().getId(),
                visit.getVisitor().getFullName(),
                visit.getHost().getId(),
                visit.getHost().getFullName(),
                visit.getVisitType(),
                visit.getStatus(),
                visit.getPurpose(),
                visit.getScheduledStart(),
                visit.getScheduledEnd());
    }
}
