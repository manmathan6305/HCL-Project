package com.hcl.vms.visitor.service;

import com.hcl.vms.visitor.dto.VisitorSummaryResponse;

import java.util.List;

public interface VisitorDirectoryService {

    List<VisitorSummaryResponse> listVisitors();

    VisitorSummaryResponse getVisitorById(Long visitorId);
}
