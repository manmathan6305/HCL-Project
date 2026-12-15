package com.hcl.vms.visitor.controller;

import com.hcl.vms.visitor.dto.HostSummaryResponse;
import com.hcl.vms.visitor.service.VisitorDirectoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/hosts")
@Tag(name = "Hosts", description = "Host employee availability endpoints")
public class HostController {

    private final VisitorDirectoryService visitorDirectoryService;

    public HostController(VisitorDirectoryService visitorDirectoryService) {
        this.visitorDirectoryService = visitorDirectoryService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY', 'HOST', 'VISITOR')")
    @Operation(summary = "List all available host employees")
    public ResponseEntity<List<HostSummaryResponse>> listAvailableHosts() {
        return ResponseEntity.ok(visitorDirectoryService.listAvailableHosts());
    }
}

