package com.hcl.vms.visitor.controller;

import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.core.exception.BlacklistedVisitorException;
import com.hcl.vms.visitor.dto.ApprovalResponse;
import com.hcl.vms.visitor.dto.PreRegisterVisitRequest;
import com.hcl.vms.visitor.dto.RescheduleVisitRequest;
import com.hcl.vms.visitor.dto.VisitDecisionRequest;
import com.hcl.vms.visitor.dto.VisitSummaryResponse;
import com.hcl.vms.visitor.dto.VisitorSelfVisitRequest;
import com.hcl.vms.visitor.dto.WalkInVisitRequest;
import com.hcl.vms.visitor.service.VisitManagementService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/visits")
public class VisitController {

    private final VisitManagementService visitManagementService;

    public VisitController(VisitManagementService visitManagementService) {
        this.visitManagementService = visitManagementService;
    }

    @PostMapping("/pre-register")
    public ResponseEntity<VisitSummaryResponse> preRegister(
            @RequestBody PreRegisterVisitRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(visitManagementService.preRegisterVisit(request));
    }

    @PostMapping("/walk-in")
    public ResponseEntity<VisitSummaryResponse> registerWalkIn(
            @RequestBody WalkInVisitRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(visitManagementService.registerWalkInVisit(request));
    }

    @PostMapping("/request")
    public ResponseEntity<VisitSummaryResponse> submitVisitorRequest(
            @RequestBody VisitorSelfVisitRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(visitManagementService.submitVisitorRequest(request));
    }

    @GetMapping
    public ResponseEntity<List<VisitSummaryResponse>> listVisits(
            @RequestParam(name = "status", required = false) VisitStatus status,
            @RequestParam(name = "hostId", required = false) Long hostId,
            @RequestParam(name = "visitorId", required = false) Long visitorId) {
        return ResponseEntity.ok(visitManagementService.listVisits(status, hostId, visitorId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<VisitSummaryResponse> getVisit(@PathVariable("id") Long id) {
        return ResponseEntity.ok(visitManagementService.getVisitById(id));
    }

    @PatchMapping("/{id}/schedule")
    public ResponseEntity<VisitSummaryResponse> reschedule(
            @PathVariable("id") Long id,
            @RequestBody RescheduleVisitRequest request) {
        return ResponseEntity.ok(visitManagementService.rescheduleVisit(id, request));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<VisitSummaryResponse> approve(
            @PathVariable("id") Long id,
            @RequestBody VisitDecisionRequest request) throws BlacklistedVisitorException {
        return ResponseEntity.ok(visitManagementService.approveVisit(id, request));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<VisitSummaryResponse> reject(
            @PathVariable("id") Long id,
            @RequestBody VisitDecisionRequest request) {
        return ResponseEntity.ok(visitManagementService.rejectVisit(id, request));
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<VisitSummaryResponse> cancel(@PathVariable("id") Long id) {
        return ResponseEntity.ok(visitManagementService.cancelVisit(id));
    }

    @GetMapping("/{id}/approvals")
    public ResponseEntity<List<ApprovalResponse>> getApprovals(@PathVariable("id") Long id) {
        return ResponseEntity.ok(visitManagementService.getApprovalsForVisit(id));
    }
}
