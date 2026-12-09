package com.hcl.vms.visitor.service;

import com.hcl.vms.visitor.dto.VisitSummaryResponse;

import java.util.List;

public interface VisitManagementService {

    List<VisitSummaryResponse> listVisits();

    VisitSummaryResponse getVisitById(Long visitId);
}
