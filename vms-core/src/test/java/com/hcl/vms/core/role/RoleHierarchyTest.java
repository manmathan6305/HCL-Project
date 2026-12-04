package com.hcl.vms.core.role;

import com.hcl.vms.core.enums.UserRole;
import com.hcl.vms.core.enums.VisitType;
import com.hcl.vms.core.model.BaseEntity;
import com.hcl.vms.core.model.RolePrincipal;
import com.hcl.vms.core.model.Visit;
import com.hcl.vms.core.model.Visitor;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoleHierarchyTest {

    @Test
    void shouldDispatchRolePrincipalMethodsPolymorphically() {
        AdminUser admin = new AdminUser(1L, "Kavya Admin", "kavya@hcl.com", "9876543210");
        SecurityOfficer security = new SecurityOfficer(2L, "Vikram Gate", "vikram@hcl.com", "9876543211", "SEC-42");
        HostEmployee host = new HostEmployee(3L, "Priya Host", "priya@hcl.com", "9876543212", "Engineering", "EMP-778");
        VisitorAccount visitor = new VisitorAccount(4L, "Arjun Visitor", "arjun@vendor.com", "9876543213", 10L);

        List<RolePrincipal> principals = List.of(admin, security, host, visitor);

        assertEquals(UserRole.ADMIN, principals.get(0).getRole());
        assertTrue(principals.get(0).canViewUnmaskedVisitorPii());
        assertTrue(principals.get(1).canViewUnmaskedVisitorPii());
        assertFalse(principals.get(2).canViewUnmaskedVisitorPii());
        assertFalse(principals.get(3).canViewUnmaskedVisitorPii());

        assertTrue(principals.get(0).getAllowedOperationsSummary().startsWith("ADMIN:"));
        assertTrue(principals.get(1).getAllowedOperationsSummary().startsWith("SECURITY:"));
        assertTrue(principals.get(2).getAllowedOperationsSummary().startsWith("HOST:"));
        assertTrue(principals.get(3).getAllowedOperationsSummary().startsWith("VISITOR:"));
    }

    @Test
    void shouldDemonstrateOverloadingAndBaseEntityPolymorphism() {
        SecurityOfficer officer = new SecurityOfficer(2L, "Vikram Gate", "vikram@hcl.com", "9876543211", "SEC-42", "NORTH-GATE");
        assertTrue(officer.canOperateGate());
        assertTrue(officer.canOperateGate("north-gate"));
        assertFalse(officer.canOperateGate("SOUTH-GATE"));

        HostEmployee host = new HostEmployee(3L, "Priya Host", "priya@hcl.com", "9876543212", "Engineering", "EMP-778");
        assertTrue(host.canApproveVisitForHost(3L));
        assertFalse(host.canApproveVisitForHost(99L));

        Visitor visitor = new Visitor(10L, "Arjun", "arjun@vendor.com", "9123456789", "Acme", "ID998811");
        LocalDateTime start = LocalDateTime.of(2026, 12, 4, 10, 0);
        Visit visit = new Visit(50L, 10L, 3L, "Sprint sync", VisitType.PRE_REGISTERED, start, start.plusHours(2), 3L);

        List<BaseEntity> entities = List.of(officer, visitor, visit);
        assertTrue(entities.get(0).entitySummary().contains("SecurityOfficer#2"));
        assertTrue(entities.get(1).entitySummary().contains("****8811"));
        assertTrue(entities.get(2).entitySummary().contains("Visit#50"));
    }
}
