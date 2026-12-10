package com.hcl.vms.visitor.controller;

import com.hcl.vms.visitor.dto.RegisterVisitorRequest;
import com.hcl.vms.visitor.dto.UpdateVisitorRequest;
import com.hcl.vms.visitor.dto.VisitorSummaryResponse;
import com.hcl.vms.visitor.service.VisitorDirectoryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/visitors")
public class VisitorController {

    private final VisitorDirectoryService visitorDirectoryService;

    public VisitorController(VisitorDirectoryService visitorDirectoryService) {
        this.visitorDirectoryService = visitorDirectoryService;
    }

    @PostMapping
    public ResponseEntity<VisitorSummaryResponse> registerVisitor(
            @RequestBody RegisterVisitorRequest request) {
        VisitorSummaryResponse created = visitorDirectoryService.registerVisitor(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<VisitorSummaryResponse>> listOrSearchVisitors(
            @RequestParam(name = "query", required = false) String query) {
        return ResponseEntity.ok(visitorDirectoryService.searchVisitors(query));
    }

    @GetMapping("/{id}")
    public ResponseEntity<VisitorSummaryResponse> getVisitor(@PathVariable("id") Long id) {
        return ResponseEntity.ok(visitorDirectoryService.getVisitorById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<VisitorSummaryResponse> updateVisitor(
            @PathVariable("id") Long id,
            @RequestBody UpdateVisitorRequest request) {
        return ResponseEntity.ok(visitorDirectoryService.updateVisitor(id, request));
    }
}
