package com.hcl.vms.visitor.controller;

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
import com.hcl.vms.visitor.service.VisitManagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
@Tag(name = "Visits", description = "Pre-registration (FR1), walk-in intake (FR2), scheduling, and approvals (FR3)")
public class VisitController {

    private final VisitManagementService visitManagementService;

    public VisitController(VisitManagementService visitManagementService) {
        this.visitManagementService = visitManagementService;
    }

    @PostMapping("/pre-register")
    @PreAuthorize("hasAnyRole('HOST', 'ADMIN')")
    @Operation(summary = "Host pre-registers an expected visitor (FR1)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Visit pre-registered"),
            @ApiResponse(responseCode = "400", description = "Invalid input, unavailable host, or overlap"),
            @ApiResponse(responseCode = "404", description = "Host or visitor not found")
    })
    public ResponseEntity<VisitSummaryResponse> preRegister(
            @Valid @RequestBody PreRegisterVisitRequest request) throws InvalidVisitRequestException {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(visitManagementService.preRegisterVisit(request));
    }

    @PostMapping("/walk-in")
    @PreAuthorize("hasAnyRole('SECURITY', 'ADMIN')")
    @Operation(summary = "Security registers a walk-in visitor for host approval (FR2)")
    public ResponseEntity<VisitSummaryResponse> registerWalkIn(
            @Valid @RequestBody WalkInVisitRequest request) throws InvalidVisitRequestException {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(visitManagementService.registerWalkInVisit(request));
    }

    @PostMapping("/request")
    @PreAuthorize("hasAnyRole('VISITOR', 'ADMIN')")
    @Operation(summary = "Visitor submits a self-service visit request")
    public ResponseEntity<VisitSummaryResponse> submitVisitorRequest(
            @Valid @RequestBody VisitorSelfVisitRequest request) throws InvalidVisitRequestException {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(visitManagementService.submitVisitorRequest(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY', 'HOST', 'VISITOR')")
    @Operation(summary = "List visits with optional status, hostId, or visitorId filters")
    public ResponseEntity<List<VisitSummaryResponse>> listVisits(
            @RequestParam(name = "status", required = false) VisitStatus status,
            @RequestParam(name = "hostId", required = false) Long hostId,
            @RequestParam(name = "visitorId", required = false) Long visitorId) {
        return ResponseEntity.ok(visitManagementService.listVisits(status, hostId, visitorId));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY', 'HOST', 'VISITOR')")
    @Operation(summary = "Fetch visit details by ID")
    public ResponseEntity<VisitSummaryResponse> getVisit(@PathVariable("id") Long id) {
        return ResponseEntity.ok(visitManagementService.getVisitById(id));
    }

    @PatchMapping("/{id}/schedule")
    @PreAuthorize("hasAnyRole('HOST', 'ADMIN')")
    @Operation(summary = "Reschedule a PENDING visit window")
    public ResponseEntity<VisitSummaryResponse> reschedule(
            @PathVariable("id") Long id,
            @Valid @RequestBody RescheduleVisitRequest request) throws InvalidVisitRequestException {
        return ResponseEntity.ok(visitManagementService.rescheduleVisit(id, request));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('HOST', 'ADMIN')")
    @Operation(summary = "Approve a pending visit after blacklist verification (FR3)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Visit approved"),
            @ApiResponse(responseCode = "404", description = "Visit not found"),
            @ApiResponse(responseCode = "409", description = "Blacklisted visitor or invalid status transition")
    })
    public ResponseEntity<VisitSummaryResponse> approve(
            @PathVariable("id") Long id,
            @Valid @RequestBody VisitDecisionRequest request) throws BlacklistedVisitorException {
        return ResponseEntity.ok(visitManagementService.approveVisit(id, request));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('HOST', 'ADMIN')")
    @Operation(summary = "Reject a pending visit with remarks")
    public ResponseEntity<VisitSummaryResponse> reject(
            @PathVariable("id") Long id,
            @Valid @RequestBody VisitDecisionRequest request) {
        return ResponseEntity.ok(visitManagementService.rejectVisit(id, request));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('HOST', 'VISITOR', 'ADMIN')")
    @Operation(summary = "Cancel a PENDING or APPROVED visit")
    public ResponseEntity<VisitSummaryResponse> cancel(@PathVariable("id") Long id) {
        return ResponseEntity.ok(visitManagementService.cancelVisit(id));
    }

    @GetMapping("/{id}/approvals")
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY', 'HOST')")
    @Operation(summary = "Retrieve nested approval audit history for a visit")
    public ResponseEntity<List<ApprovalResponse>> getApprovals(@PathVariable("id") Long id) {
        return ResponseEntity.ok(visitManagementService.getApprovalsForVisit(id));
    }
}
