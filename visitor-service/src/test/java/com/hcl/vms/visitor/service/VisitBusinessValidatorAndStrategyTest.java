package com.hcl.vms.visitor.service;

import com.hcl.vms.core.enums.UserRole;
import com.hcl.vms.core.enums.VisitType;
import com.hcl.vms.core.exception.InvalidVisitRequestException;
import com.hcl.vms.visitor.dto.VisitDecisionRequest;
import com.hcl.vms.visitor.dto.VisitorSelfVisitRequest;
import com.hcl.vms.visitor.entity.ApprovalEntity;
import com.hcl.vms.visitor.entity.HostEntity;
import com.hcl.vms.visitor.entity.VisitEntity;
import com.hcl.vms.visitor.entity.VisitorEntity;
import com.hcl.vms.visitor.repository.ApprovalRepository;
import com.hcl.vms.visitor.repository.HostRepository;
import com.hcl.vms.visitor.repository.VisitRepository;
import com.hcl.vms.visitor.repository.VisitorRepository;
import com.hcl.vms.visitor.security.VmsAuthenticatedUser;
import com.hcl.vms.visitor.service.strategy.PreRegisteredVisitApprovalStrategy;
import com.hcl.vms.visitor.service.strategy.VisitApprovalStrategyResolver;
import com.hcl.vms.visitor.service.strategy.WalkInVisitApprovalStrategy;
import com.hcl.vms.visitor.validation.VisitBusinessValidator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VisitBusinessValidatorAndStrategyTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldUseTargetedRepositoryOverlapQueryInsteadOfLoadingAllVisits() throws Exception {
        VisitRepository visitRepository = mock(VisitRepository.class);
        VisitBusinessValidator validator = new VisitBusinessValidator(visitRepository);

        LocalDateTime start = LocalDateTime.of(2026, 12, 24, 10, 0);
        LocalDateTime end = start.plusHours(2);

        when(visitRepository.existsOverlappingActiveVisit(eq(10L), anyCollection(), eq(start), eq(end), eq(null)))
                .thenReturn(true);

        assertThrows(InvalidVisitRequestException.class,
                () -> validator.validateNoOverlappingActiveVisit(10L, start, end, null));
        verify(visitRepository, never()).findAllWithDetails();
    }

    @Test
    void shouldSelectApprovalStrategiesAndRequireWalkInRemarks() throws Exception {
        VisitRepository visitRepository = mock(VisitRepository.class);
        VisitBusinessValidator validator = new VisitBusinessValidator(visitRepository);
        VisitApprovalStrategyResolver resolver = new VisitApprovalStrategyResolver(List.of(
                new PreRegisteredVisitApprovalStrategy(validator),
                new WalkInVisitApprovalStrategy(validator)));

        VisitorEntity cleanVisitor = new VisitorEntity();
        cleanVisitor.setBlacklisted(false);
        VisitEntity walkIn = new VisitEntity();
        walkIn.setVisitor(cleanVisitor);
        walkIn.setVisitType(VisitType.WALK_IN);

        assertThrows(IllegalArgumentException.class, () -> resolver.resolve(VisitType.WALK_IN)
                .validateApproval(walkIn, new VisitDecisionRequest(3L, "  ")));

        resolver.resolve(VisitType.WALK_IN)
                .validateApproval(walkIn, new VisitDecisionRequest(3L, "ID verified at gate"));
    }

    @Test
    void shouldBindCreatedByUserToAuthenticatedNonAdminJwtCaller() throws Exception {
        VisitRepository visitRepository = mock(VisitRepository.class);
        VisitorRepository visitorRepository = mock(VisitorRepository.class);
        HostRepository hostRepository = mock(HostRepository.class);
        ApprovalRepository approvalRepository = mock(ApprovalRepository.class);
        VisitBusinessValidator validator = new VisitBusinessValidator(visitRepository);
        VisitApprovalStrategyResolver resolver = new VisitApprovalStrategyResolver(List.of(
                new PreRegisteredVisitApprovalStrategy(validator)));

        VisitManagementServiceImpl service = new VisitManagementServiceImpl(
                visitRepository, visitorRepository, hostRepository, approvalRepository, validator, resolver);

        VmsAuthenticatedUser caller = new VmsAuthenticatedUser(
                44L, "visitor44@vms.local", "Visitor 44", UserRole.VISITOR);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(caller, null, List.of()));

        HostEntity host = new HostEntity();
        host.setAuthUserId(3L);
        host.setFullName("Priya Host");
        host.setAvailable(true);
        VisitorEntity visitor = new VisitorEntity();
        visitor.setFullName("Meera Rao");

        when(hostRepository.findById(1L)).thenReturn(Optional.of(host));
        when(visitorRepository.findById(2L)).thenReturn(Optional.of(visitor));
        when(visitRepository.save(any(VisitEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        LocalDateTime start = LocalDateTime.of(2026, 12, 26, 9, 0);
        service.submitVisitorRequest(new VisitorSelfVisitRequest(
                2L, 1L, 999L, "Spoofed creator id test", start, start.plusHours(1)));

        org.mockito.ArgumentCaptor<VisitEntity> visitCaptor = org.mockito.ArgumentCaptor.forClass(VisitEntity.class);
        verify(visitRepository).save(visitCaptor.capture());
        assertEquals(44L, visitCaptor.getValue().getCreatedByUserId());
        verify(approvalRepository, never()).save(any(ApprovalEntity.class));
    }
}
