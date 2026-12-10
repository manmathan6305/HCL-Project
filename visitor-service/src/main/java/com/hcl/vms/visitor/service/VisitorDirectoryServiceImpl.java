package com.hcl.vms.visitor.service;

import com.hcl.vms.core.constant.Constants;
import com.hcl.vms.core.exception.ResourceNotFoundException;
import com.hcl.vms.visitor.dto.HostSummaryResponse;
import com.hcl.vms.visitor.dto.RegisterVisitorRequest;
import com.hcl.vms.visitor.dto.UpdateVisitorRequest;
import com.hcl.vms.visitor.dto.VisitorSummaryResponse;
import com.hcl.vms.visitor.entity.HostEntity;
import com.hcl.vms.visitor.entity.VisitorEntity;
import com.hcl.vms.visitor.repository.HostRepository;
import com.hcl.vms.visitor.repository.VisitorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class VisitorDirectoryServiceImpl implements VisitorDirectoryService {

    private final VisitorRepository visitorRepository;
    private final HostRepository hostRepository;

    public VisitorDirectoryServiceImpl(VisitorRepository visitorRepository, HostRepository hostRepository) {
        this.visitorRepository = visitorRepository;
        this.hostRepository = hostRepository;
    }

    @Override
    @Transactional
    public VisitorSummaryResponse registerVisitor(RegisterVisitorRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (visitorRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new IllegalArgumentException("Visitor already registered with email: " + normalizedEmail);
        }

        VisitorEntity entity = new VisitorEntity();
        entity.setFullName(request.fullName().trim());
        entity.setEmail(normalizedEmail);
        entity.setPhone(request.phone().trim());
        entity.setCompany(request.company() == null || request.company().isBlank()
                ? "Independent" : request.company().trim());
        entity.setGovIdNumber(request.govIdNumber().trim());
        if (request.idImagePath() != null && !request.idImagePath().isBlank()) {
            entity.setIdImagePath(request.idImagePath().trim());
            entity.setIdImageCapturedAt(LocalDateTime.now());
        }
        entity.setBlacklisted(false);

        return toSummaryResponse(visitorRepository.save(entity));
    }

    @Override
    @Transactional
    public VisitorSummaryResponse updateVisitor(Long visitorId, UpdateVisitorRequest request) {
        VisitorEntity entity = visitorRepository.findById(visitorId)
                .orElseThrow(() -> new ResourceNotFoundException("Visitor", visitorId));
        entity.setFullName(request.fullName().trim());
        entity.setPhone(request.phone().trim());
        entity.setCompany(request.company() == null || request.company().isBlank()
                ? "Independent" : request.company().trim());
        return toSummaryResponse(visitorRepository.save(entity));
    }

    @Override
    public List<VisitorSummaryResponse> listVisitors() {
        return visitorRepository.findAll().stream()
                .map(this::toSummaryResponse)
                .toList();
    }

    @Override
    public List<VisitorSummaryResponse> searchVisitors(String query) {
        if (query == null || query.isBlank()) {
            return listVisitors();
        }
        String trimmed = query.trim();
        return visitorRepository
                .findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrderByFullNameAsc(trimmed, trimmed)
                .stream()
                .map(this::toSummaryResponse)
                .toList();
    }

    @Override
    public VisitorSummaryResponse getVisitorById(Long visitorId) {
        VisitorEntity entity = visitorRepository.findById(visitorId)
                .orElseThrow(() -> new ResourceNotFoundException("Visitor", visitorId));
        return toSummaryResponse(entity);
    }

    @Override
    public List<HostSummaryResponse> listAvailableHosts() {
        return hostRepository.findAll().stream()
                .filter(HostEntity::isAvailable)
                .map(h -> new HostSummaryResponse(
                        h.getId(),
                        h.getAuthUserId(),
                        h.getFullName(),
                        h.getEmail(),
                        h.getEmployeeCode(),
                        h.getDepartment(),
                        h.getOfficeLocation(),
                        h.isAvailable()))
                .toList();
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
