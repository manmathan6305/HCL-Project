package com.hcl.vms.visitor.dto;

import java.time.LocalDateTime;

/**
 * Response DTO representing an approval/rejection audit record for a visit.
 */
public record ApprovalResponse(
        Long id,
        Long visitId,
        Long approverUserId,
        String decision,
        boolean blacklistChecked,
        String remarks,
        LocalDateTime decidedAt) {
}
