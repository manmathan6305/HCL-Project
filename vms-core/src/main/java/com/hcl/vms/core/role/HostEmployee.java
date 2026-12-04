package com.hcl.vms.core.role;

import com.hcl.vms.core.constant.Constants;
import com.hcl.vms.core.enums.UserRole;
import com.hcl.vms.core.model.User;
import com.hcl.vms.core.util.ValidationSupport;

/**
 * Host employee role specialization authorized to pre-register visitors (FR1)
 * and approve or reject incoming visit requests (FR2, FR3).
 */
public class HostEmployee extends User {

    private final String employeeCode;
    private final int maxConcurrentVisits;

    public HostEmployee(long id, String fullName, String email, String phone, String department, String employeeCode) {
        this(id, fullName, email, phone, department, employeeCode, 5);
    }

    public HostEmployee(
            long id,
            String fullName,
            String email,
            String phone,
            String department,
            String employeeCode,
            int maxConcurrentVisits) {
        super(id, fullName, email, phone, department, UserRole.HOST, true, java.time.LocalDateTime.now());
        this.employeeCode = ValidationSupport.requireNonBlank(employeeCode, "employeeCode", Constants.MAX_NAME_LENGTH);
        if (maxConcurrentVisits <= 0) {
            throw new IllegalArgumentException("maxConcurrentVisits must be positive");
        }
        this.maxConcurrentVisits = maxConcurrentVisits;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public int getMaxConcurrentVisits() {
        return maxConcurrentVisits;
    }

    public boolean canApproveVisitForHost(long targetHostUserId) {
        return isActive() && getId() == targetHostUserId;
    }

    @Override
    public String getAllowedOperationsSummary() {
        return "HOST: Pre-register visitors (FR1), approve/reject visit requests, view approved pass info";
    }

    @Override
    public String entitySummary() {
        return "HostEmployee#" + getId() + " (" + getFullName() + ", code=" + employeeCode + ")";
    }
}
