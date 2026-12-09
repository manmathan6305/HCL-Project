package com.hcl.vms.visitor.controller;

import com.hcl.vms.visitor.config.VisitorServiceProperties;
import com.hcl.vms.visitor.dto.ServiceArchitectureInfoResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/visitors")
public class VisitorServiceHealthController {

    private final VisitorServiceProperties properties;
    private final String applicationName;

    public VisitorServiceHealthController(
            VisitorServiceProperties properties,
            @Value("${spring.application.name}") String applicationName) {
        this.properties = properties;
        this.applicationName = applicationName;
    }

    @GetMapping("/health")
    public ResponseEntity<ServiceArchitectureInfoResponse> healthInfo() {
        return ResponseEntity.ok(new ServiceArchitectureInfoResponse(
                applicationName,
                properties.environmentMode(),
                properties.idRetentionDays(),
                properties.defaultPageSize(),
                Instant.now()));
    }
}
