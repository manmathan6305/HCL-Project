package com.hcl.vms.visitor.controller;

import com.hcl.vms.visitor.dto.VisitorSummaryResponse;
import com.hcl.vms.visitor.service.VisitorDirectoryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/visitors")
public class VisitorController {

    private final VisitorDirectoryService visitorDirectoryService;

    public VisitorController(VisitorDirectoryService visitorDirectoryService) {
        this.visitorDirectoryService = visitorDirectoryService;
    }

    @GetMapping
    public ResponseEntity<List<VisitorSummaryResponse>> listVisitors() {
        return ResponseEntity.ok(visitorDirectoryService.listVisitors());
    }

    @GetMapping("/{id}")
    public ResponseEntity<VisitorSummaryResponse> getVisitor(@PathVariable Long id) {
        return ResponseEntity.ok(visitorDirectoryService.getVisitorById(id));
    }
}
