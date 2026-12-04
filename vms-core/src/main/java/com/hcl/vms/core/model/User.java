package com.hcl.vms.core.model;

import com.hcl.vms.core.constant.Constants;
import com.hcl.vms.core.enums.UserRole;
import com.hcl.vms.core.util.ValidationSupport;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Represents an authenticated system user (Admin, Security, Host, or Visitor).
 *
 * <p>Demonstrates strict encapsulation, constructor overloading via {@code this(...)},
 * defensive validation, and controlled mutators.
 */
public class User extends BaseEntity implements RolePrincipal {

    private String fullName;
    private String email;
    private String phone;
    private String department;
    private UserRole role;
    private boolean active;

    /**
     * Convenience constructor for creating a new active user with the default department.
     */
    public User(long id, String fullName, String email, String phone, UserRole role) {
        this(id, fullName, email, phone, Constants.DEFAULT_DEPARTMENT, role, true, LocalDateTime.now());
    }

    /**
     * Full constructor with defensive validation for all fields.
     */
    public User(
            long id,
            String fullName,
            String email,
            String phone,
            String department,
            UserRole role,
            boolean active,
            LocalDateTime createdAt) {
        super(id, "userId", createdAt);
        this.fullName = ValidationSupport.requireNonBlank(fullName, "fullName", Constants.MAX_NAME_LENGTH);
        this.email = ValidationSupport.requireValidEmail(email);
        this.phone = ValidationSupport.requireValidPhone(phone);
        this.department = normalizeDepartment(department);
        this.role = ValidationSupport.requireNonNullValue(role, "role");
        this.active = active;
    }

    private String normalizeDepartment(String department) {
        if (department == null || department.isBlank()) {
            return Constants.DEFAULT_DEPARTMENT;
        }
        return ValidationSupport.requireNonBlank(department, "department", Constants.MAX_NAME_LENGTH);
    }

    @Override
    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getDepartment() {
        return department;
    }

    @Override
    public UserRole getRole() {
        return role;
    }

    @Override
    public boolean isActive() {
        return active;
    }

    public void updateContactDetails(String newPhone, String newDepartment) {
        this.phone = ValidationSupport.requireValidPhone(newPhone);
        this.department = normalizeDepartment(newDepartment);
        markUpdated();
    }

    public void rename(String newFullName) {
        this.fullName = ValidationSupport.requireNonBlank(newFullName, "fullName", Constants.MAX_NAME_LENGTH);
        markUpdated();
    }

    public void changeRole(UserRole newRole) {
        this.role = ValidationSupport.requireNonNullValue(newRole, "role");
        markUpdated();
    }

    public void activate() {
        this.active = true;
        markUpdated();
    }

    public void deactivate() {
        this.active = false;
        markUpdated();
    }

    @Override
    public boolean canViewUnmaskedVisitorPii() {
        return active && role.canAccessFullPii();
    }

    @Override
    public String getAllowedOperationsSummary() {
        return "Standard " + role.getDisplayName() + " permissions";
    }

    @Override
    public String entitySummary() {
        return "User#" + getId() + " (" + fullName + ", role=" + role + ", active=" + active + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof User other) || !super.equals(o)) {
            return false;
        }
        return Objects.equals(email, other.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), email);
    }

    @Override
    public String toString() {
        return "User{id=" + getId()
                + ", fullName='" + fullName + '\''
                + ", role=" + role
                + ", department='" + department + '\''
                + ", active=" + active
                + '}';
    }
}
