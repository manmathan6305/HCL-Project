package com.hcl.vms.visitor.service;

import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.core.exception.BlacklistedVisitorException;
import com.hcl.vms.core.exception.InvalidVisitRequestException;
import com.hcl.vms.visitor.dto.ApprovalResponse;
import com.hcl.vms.visitor.dto.PreRegisterVisitRequest;
import com.hcl.vms.visitor.dto.RescheduleVisitRequest;
import com.hcl.vms.visitor.dto.VisitDecisionRequest;
import com.hcl.vms.visitor.dto.VisitSummaryResponse;
import com.hcl.vms.visitor.dto.VisitorSelfVisitRequest;
import com.hcl.vms.visitor.dto.WalkInVisitRequest;

import java.util.List;

public interface VisitManagementService {

    VisitSummaryResponse preRegisterVisit(PreRegisterVisitRequest request) throws InvalidVisitRequestException;

    VisitSummaryResponse registerWalkInVisit(WalkInVisitRequest request) throws InvalidVisitRequestException;

    VisitSummaryResponse submitVisitorRequest(VisitorSelfVisitRequest request) throws InvalidVisitRequestException;

    List<VisitSummaryResponse> listVisits(VisitStatus status, Long hostId, Long visitorId);

    VisitSummaryResponse getVisitById(Long visitId);

    VisitSummaryResponse rescheduleVisit(Long visitId, RescheduleVisitRequest request)
            throws InvalidVisitRequestException;

    VisitSummaryResponse approveVisit(Long visitId, VisitDecisionRequest request) throws BlacklistedVisitorException;

    VisitSummaryResponse rejectVisit(Long visitId, VisitDecisionRequest request);

    VisitSummaryResponse cancelVisit(Long visitId);

    List<ApprovalResponse> getApprovalsForVisit(Long visitId);
}
