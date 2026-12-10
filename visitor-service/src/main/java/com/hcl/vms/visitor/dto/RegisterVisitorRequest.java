package com.hcl.vms.visitor.dto;

/**
 * Request DTO for registering a visitor profile (FR1/FR2/Visitor portal).
 */
public record RegisterVisitorRequest(
        String fullName,
        String email,
        String phone,
        String company,
        String govIdNumber,
        String idImagePath) {
}
