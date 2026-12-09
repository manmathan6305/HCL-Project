package com.hcl.vms.visitor.controller;

import com.hcl.vms.visitor.dto.VisitSummaryResponse;
import com.hcl.vms.visitor.service.VisitManagementService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/visits")
public class VisitController {

    private final VisitManagementService visitManagementService;

    public VisitController(VisitManagementService visitManagementService) {
        this.visitManagementService = visitManagementService;
    }

    @GetMapping
    public ResponseEntity<List<VisitSummaryResponse>> listVisits() {
        return ResponseEntity.ok(visitManagementService.listVisits());
    }

    @GetMapping("/{id}")
    public ResponseEntity<VisitSummaryResponse> getVisit(@PathVariable Long id) {
        return ResponseEntity.ok(visitManagementService.getVisitById(id));
    }
}
