package com.hcl.vms.visitor.dto;

/**
 * Response DTO summarizing an available host employee.
 */
public record HostSummaryResponse(
        Long id,
        Long authUserId,
        String fullName,
        String email,
        String employeeCode,
        String department,
        String officeLocation,
        boolean available) {
}
