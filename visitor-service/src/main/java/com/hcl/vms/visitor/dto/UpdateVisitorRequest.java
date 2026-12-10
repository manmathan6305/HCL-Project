package com.hcl.vms.visitor.dto;

/**
 * Request DTO for updating mutable visitor contact details.
 */
public record UpdateVisitorRequest(
        String fullName,
        String phone,
        String company) {
}
