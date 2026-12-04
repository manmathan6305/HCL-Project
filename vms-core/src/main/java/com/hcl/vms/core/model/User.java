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
public class User {

    private final long id;
    private String fullName;
    private String email;
    private String phone;
    private String department;
    private UserRole role;
    private boolean active;
    private final LocalDateTime createdAt;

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
        this.id = ValidationSupport.requirePositiveId(id, "userId");
        this.fullName = ValidationSupport.requireNonBlank(fullName, "fullName", Constants.MAX_NAME_LENGTH);
        this.email = ValidationSupport.requireValidEmail(email);
        this.phone = ValidationSupport.requireValidPhone(phone);
        this.department = normalizeDepartment(department);
        this.role = ValidationSupport.requireNonNullValue(role, "role");
        this.active = active;
        this.createdAt = ValidationSupport.requireNonNullValue(createdAt, "createdAt");
    }

    private String normalizeDepartment(String department) {
        if (department == null || department.isBlank()) {
            return Constants.DEFAULT_DEPARTMENT;
        }
        return ValidationSupport.requireNonBlank(department, "department", Constants.MAX_NAME_LENGTH);
    }

    public long getId() {
        return id;
    }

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

    public UserRole getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void updateContactDetails(String newPhone, String newDepartment) {
        this.phone = ValidationSupport.requireValidPhone(newPhone);
        this.department = normalizeDepartment(newDepartment);
    }

    public void rename(String newFullName) {
        this.fullName = ValidationSupport.requireNonBlank(newFullName, "fullName", Constants.MAX_NAME_LENGTH);
    }

    public void changeRole(UserRole newRole) {
        this.role = ValidationSupport.requireNonNullValue(newRole, "role");
    }

    public void activate() {
        this.active = true;
    }

    public void deactivate() {
        this.active = false;
    }

    public boolean canViewUnmaskedVisitorPii() {
        return active && role.canAccessFullPii();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof User other)) {
            return false;
        }
        return id == other.id && Objects.equals(email, other.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, email);
    }

    @Override
    public String toString() {
        return "User{id=" + id
                + ", fullName='" + fullName + '\''
                + ", role=" + role
                + ", department='" + department + '\''
                + ", active=" + active
                + '}';
    }
}
