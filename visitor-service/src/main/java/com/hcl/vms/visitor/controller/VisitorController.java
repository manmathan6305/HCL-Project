package com.hcl.vms.visitor.controller;

import com.hcl.vms.visitor.dto.RegisterVisitorRequest;
import com.hcl.vms.visitor.dto.UpdateVisitorRequest;
import com.hcl.vms.visitor.dto.VisitorSummaryResponse;
import com.hcl.vms.visitor.service.VisitorDirectoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
@Tag(name = "Visitors", description = "Visitor registration, profile search, and updates")
public class VisitorController {

    private final VisitorDirectoryService visitorDirectoryService;

    public VisitorController(VisitorDirectoryService visitorDirectoryService) {
        this.visitorDirectoryService = visitorDirectoryService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY', 'HOST', 'VISITOR')")
    @Operation(summary = "Register a new visitor profile")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Visitor registered"),
            @ApiResponse(responseCode = "400", description = "Validation error or duplicate email")
    })
    public ResponseEntity<VisitorSummaryResponse> registerVisitor(
            @Valid @RequestBody RegisterVisitorRequest request) {
        VisitorSummaryResponse created = visitorDirectoryService.registerVisitor(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY', 'HOST')")
    @Operation(summary = "List or search visitors by name or email")
    public ResponseEntity<List<VisitorSummaryResponse>> listOrSearchVisitors(
            @RequestParam(name = "query", required = false) String query) {
        return ResponseEntity.ok(visitorDirectoryService.searchVisitors(query));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY', 'HOST', 'VISITOR')")
    @Operation(summary = "Get a masked visitor summary by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Visitor found"),
            @ApiResponse(responseCode = "404", description = "Visitor not found")
    })
    public ResponseEntity<VisitorSummaryResponse> getVisitor(@PathVariable("id") Long id) {
        return ResponseEntity.ok(visitorDirectoryService.getVisitorById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SECURITY', 'VISITOR')")
    @Operation(summary = "Update visitor contact details")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Visitor updated"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "404", description = "Visitor not found")
    })
    public ResponseEntity<VisitorSummaryResponse> updateVisitor(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateVisitorRequest request) {
        return ResponseEntity.ok(visitorDirectoryService.updateVisitor(id, request));
    }
}
