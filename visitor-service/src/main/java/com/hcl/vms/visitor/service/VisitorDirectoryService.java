package com.hcl.vms.visitor.service;

import com.hcl.vms.visitor.dto.HostSummaryResponse;
import com.hcl.vms.visitor.dto.RegisterVisitorRequest;
import com.hcl.vms.visitor.dto.UpdateVisitorRequest;
import com.hcl.vms.visitor.dto.VisitorSummaryResponse;

import java.util.List;

public interface VisitorDirectoryService {

    VisitorSummaryResponse registerVisitor(RegisterVisitorRequest request);

    VisitorSummaryResponse updateVisitor(Long visitorId, UpdateVisitorRequest request);

    List<VisitorSummaryResponse> listVisitors();

    List<VisitorSummaryResponse> searchVisitors(String query);

    VisitorSummaryResponse getVisitorById(Long visitorId);

    List<HostSummaryResponse> listAvailableHosts();
}
