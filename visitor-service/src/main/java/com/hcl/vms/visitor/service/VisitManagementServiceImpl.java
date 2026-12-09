package com.hcl.vms.visitor.service;

import com.hcl.vms.core.exception.ResourceNotFoundException;
import com.hcl.vms.visitor.dto.VisitSummaryResponse;
import com.hcl.vms.visitor.entity.VisitEntity;
import com.hcl.vms.visitor.repository.VisitRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class VisitManagementServiceImpl implements VisitManagementService {

    private final VisitRepository visitRepository;

    public VisitManagementServiceImpl(VisitRepository visitRepository) {
        this.visitRepository = visitRepository;
    }

    @Override
    public List<VisitSummaryResponse> listVisits() {
        return visitRepository.findAllWithDetails().stream()
                .map(this::toSummaryResponse)
                .toList();
    }

    @Override
    public VisitSummaryResponse getVisitById(Long visitId) {
        VisitEntity visit = visitRepository.findById(visitId)
                .orElseThrow(() -> new ResourceNotFoundException("Visit", visitId));
        return toSummaryResponse(visit);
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
