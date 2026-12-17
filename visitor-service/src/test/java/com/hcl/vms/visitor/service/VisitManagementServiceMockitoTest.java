package com.hcl.vms.visitor.service;

import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.core.enums.VisitType;
import com.hcl.vms.core.exception.BlacklistedVisitorException;
import com.hcl.vms.core.exception.InvalidVisitRequestException;
import com.hcl.vms.core.exception.ResourceNotFoundException;
import com.hcl.vms.visitor.dto.PreRegisterVisitRequest;
import com.hcl.vms.visitor.dto.RescheduleVisitRequest;
import com.hcl.vms.visitor.dto.VisitDecisionRequest;
import com.hcl.vms.visitor.dto.VisitSummaryResponse;
import com.hcl.vms.visitor.entity.ApprovalEntity;
import com.hcl.vms.visitor.entity.HostEntity;
import com.hcl.vms.visitor.entity.VisitEntity;
import com.hcl.vms.visitor.entity.VisitorEntity;
import com.hcl.vms.visitor.repository.ApprovalRepository;
import com.hcl.vms.visitor.repository.HostRepository;
import com.hcl.vms.visitor.repository.VisitRepository;
import com.hcl.vms.visitor.repository.VisitorRepository;
import com.hcl.vms.visitor.service.strategy.VisitApprovalStrategy;
import com.hcl.vms.visitor.service.strategy.VisitApprovalStrategyResolver;
import com.hcl.vms.visitor.validation.VisitBusinessValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VisitManagementServiceMockitoTest {

    @Mock
    private VisitRepository visitRepository;
    @Mock
    private VisitorRepository visitorRepository;
    @Mock
    private HostRepository hostRepository;
    @Mock
    private ApprovalRepository approvalRepository;
    @Mock
    private VisitBusinessValidator businessValidator;
    @Mock
    private VisitApprovalStrategyResolver approvalStrategyResolver;
    @Mock
    private VisitApprovalStrategy approvalStrategy;

    @InjectMocks
    private VisitManagementServiceImpl service;

    private final LocalDateTime start = LocalDateTime.of(2026, 12, 20, 10, 0);
    private final LocalDateTime end = LocalDateTime.of(2026, 12, 20, 12, 0);

    @Test
    void shouldPreRegisterAndApproveVisitViaMockedDependencies() throws Exception {
        HostEntity host = new HostEntity();
        host.setAuthUserId(3L);
        host.setFullName("Priya Host");
        host.setAvailable(true);

        VisitorEntity visitor = new VisitorEntity();
        visitor.setFullName("Arjun Mehta");
        visitor.setGovIdNumber("ID9988");

        when(hostRepository.findById(1L)).thenReturn(Optional.of(host));
        when(visitorRepository.findById(10L)).thenReturn(Optional.of(visitor));
        when(visitRepository.save(any(VisitEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        VisitSummaryResponse created = service.preRegisterVisit(
                new PreRegisterVisitRequest(10L, 1L, "Sprint review", start, end));
        assertEquals(VisitType.PRE_REGISTERED, created.visitType());
        assertEquals(VisitStatus.PENDING, created.status());

        VisitEntity pendingVisit = new VisitEntity();
        pendingVisit.setVisitor(visitor);
        pendingVisit.setHost(host);
        pendingVisit.setStatus(VisitStatus.PENDING);
        pendingVisit.setVisitType(VisitType.PRE_REGISTERED);
        pendingVisit.setScheduledStart(start);
        pendingVisit.setScheduledEnd(end);

        when(visitRepository.findByIdWithDetails(50L)).thenReturn(Optional.of(pendingVisit));
        when(approvalStrategyResolver.resolve(VisitType.PRE_REGISTERED)).thenReturn(approvalStrategy);
        VisitSummaryResponse approved = service.approveVisit(50L, new VisitDecisionRequest(3L, "OK"));
        assertEquals(VisitStatus.APPROVED, approved.status());
        verify(approvalStrategy).validateApproval(pendingVisit, new VisitDecisionRequest(3L, "OK"));
        verify(approvalRepository).save(any(ApprovalEntity.class));
    }

    @Test
    void shouldPropagateBusinessValidatorFailuresAndEdgeStateErrors() throws Exception {
        HostEntity unavailableHost = new HostEntity();
        unavailableHost.setAvailable(false);
        when(hostRepository.findById(1L)).thenReturn(Optional.of(unavailableHost));
        doThrow(new InvalidVisitRequestException("Host unavailable"))
                .when(businessValidator).validateHostAvailable(unavailableHost);

        assertThrows(InvalidVisitRequestException.class, () -> service.preRegisterVisit(
                new PreRegisterVisitRequest(10L, 1L, "Test", start, end)));
        verify(visitRepository, never()).save(any());

        when(hostRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.preRegisterVisit(
                new PreRegisterVisitRequest(10L, 99L, "Missing", start, end)));

        VisitEntity rejected = new VisitEntity();
        rejected.setVisitor(new VisitorEntity());
        rejected.setHost(new HostEntity());
        rejected.setVisitType(VisitType.PRE_REGISTERED);
        rejected.setStatus(VisitStatus.REJECTED);
        when(visitRepository.findByIdWithDetails(77L)).thenReturn(Optional.of(rejected));

        assertThrows(IllegalStateException.class,
                () -> service.rescheduleVisit(77L, new RescheduleVisitRequest(start, end)));
        assertThrows(IllegalStateException.class, () -> service.cancelVisit(77L));

        when(approvalStrategyResolver.resolve(VisitType.PRE_REGISTERED)).thenReturn(approvalStrategy);
        doThrow(new BlacklistedVisitorException(10L, "Blacklisted"))
                .when(approvalStrategy).validateApproval(any(), any());
        assertThrows(BlacklistedVisitorException.class,
                () -> service.approveVisit(77L, new VisitDecisionRequest(3L, "Blocked")));
    }
}
