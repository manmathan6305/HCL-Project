package com.hcl.vms.visitor.dto;

/**
 * Request DTO for host approval or rejection of a visit request.
 */
public record VisitDecisionRequest(
        Long approverUserId,
        String remarks) {
}
