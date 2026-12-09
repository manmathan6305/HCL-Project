package com.hcl.vms.visitor.service;

import com.hcl.vms.core.constant.Constants;
import com.hcl.vms.core.exception.ResourceNotFoundException;
import com.hcl.vms.visitor.dto.VisitorSummaryResponse;
import com.hcl.vms.visitor.entity.VisitorEntity;
import com.hcl.vms.visitor.repository.VisitorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class VisitorDirectoryServiceImpl implements VisitorDirectoryService {

    private final VisitorRepository visitorRepository;

    public VisitorDirectoryServiceImpl(VisitorRepository visitorRepository) {
        this.visitorRepository = visitorRepository;
    }

    @Override
    public List<VisitorSummaryResponse> listVisitors() {
        return visitorRepository.findAll().stream()
                .map(this::toSummaryResponse)
                .toList();
    }

    @Override
    public VisitorSummaryResponse getVisitorById(Long visitorId) {
        VisitorEntity entity = visitorRepository.findById(visitorId)
                .orElseThrow(() -> new ResourceNotFoundException("Visitor", visitorId));
        return toSummaryResponse(entity);
    }

    private VisitorSummaryResponse toSummaryResponse(VisitorEntity entity) {
        String rawGovId = entity.getGovIdNumber();
        String masked = rawGovId.length() >= Constants.MASK_VISIBLE_SUFFIX_LENGTH
                ? Constants.MASK_PREFIX + rawGovId.substring(rawGovId.length() - Constants.MASK_VISIBLE_SUFFIX_LENGTH)
                : Constants.MASK_PREFIX;

        return new VisitorSummaryResponse(
                entity.getId(),
                entity.getFullName(),
                entity.getEmail(),
                entity.getCompany(),
                masked,
                entity.isBlacklisted(),
                entity.getCreatedAt());
    }
}
