package com.hcl.vms.core.model;

import com.hcl.vms.core.constant.Constants;
import com.hcl.vms.core.enums.UserRole;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserTest {

    @Test
    void shouldCreateActiveUserWithConvenienceConstructor() {
        User host = new User(101L, "Priya Nair", "PRIYA.NAIR@HCL.COM", "+91 98765-43210", UserRole.HOST);

        assertEquals(101L, host.getId());
        assertEquals("Priya Nair", host.getFullName());
        assertEquals("priya.nair@hcl.com", host.getEmail());
        assertEquals("+919876543210", host.getPhone());
        assertEquals(Constants.DEFAULT_DEPARTMENT, host.getDepartment());
        assertEquals(UserRole.HOST, host.getRole());
        assertTrue(host.isActive());
        assertFalse(host.canViewUnmaskedVisitorPii());
    }

    @Test
    void shouldRestrictFullPiiAccessToActiveAdminAndSecurityOnly() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 4, 10, 0);
        User admin = new User(1L, "Admin User", "admin@hcl.com", "9876543210", "IT", UserRole.ADMIN, true, now);
        User security = new User(2L, "Gate Officer", "sec@hcl.com", "9876543211", "Security", UserRole.SECURITY, true, now);
        User host = new User(3L, "Host User", "host@hcl.com", "9876543212", "Engineering", UserRole.HOST, true, now);
        User visitor = new User(4L, "Visitor User", "vis@example.com", "9876543213", "", UserRole.VISITOR, true, now);

        assertTrue(admin.canViewUnmaskedVisitorPii());
        assertTrue(security.canViewUnmaskedVisitorPii());
        assertFalse(host.canViewUnmaskedVisitorPii());
        assertFalse(visitor.canViewUnmaskedVisitorPii());

        security.deactivate();
        assertFalse(security.canViewUnmaskedVisitorPii());
    }

    @Test
    void shouldRejectInvalidUserInputs() {
        assertThrows(IllegalArgumentException.class,
                () -> new User(0L, "Bad Id", "a@b.com", "9876543210", UserRole.HOST));
        assertThrows(IllegalArgumentException.class,
                () -> new User(1L, "   ", "a@b.com", "9876543210", UserRole.HOST));
        assertThrows(IllegalArgumentException.class,
                () -> new User(1L, "Invalid Email", "not-an-email", "9876543210", UserRole.HOST));
        assertThrows(IllegalArgumentException.class,
                () -> new User(1L, "Short Phone", "a@b.com", "12345", UserRole.HOST));
        assertThrows(NullPointerException.class,
                () -> new User(1L, "Null Role", "a@b.com", "9876543210", null));
    }

    @Test
    void shouldPreventConstantsInstantiation() throws Exception {
        Constructor<Constants> constructor = Constants.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        InvocationTargetException ex = assertThrows(InvocationTargetException.class, constructor::newInstance);
        assertTrue(ex.getCause() instanceof UnsupportedOperationException);
    }
}
