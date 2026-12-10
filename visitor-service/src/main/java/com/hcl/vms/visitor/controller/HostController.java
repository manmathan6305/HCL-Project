package com.hcl.vms.visitor.controller;

import com.hcl.vms.visitor.dto.HostSummaryResponse;
import com.hcl.vms.visitor.service.VisitorDirectoryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/hosts")
public class HostController {

    private final VisitorDirectoryService visitorDirectoryService;

    public HostController(VisitorDirectoryService visitorDirectoryService) {
        this.visitorDirectoryService = visitorDirectoryService;
    }

    @GetMapping
    public ResponseEntity<List<HostSummaryResponse>> listAvailableHosts() {
        return ResponseEntity.ok(visitorDirectoryService.listAvailableHosts());
    }
}
