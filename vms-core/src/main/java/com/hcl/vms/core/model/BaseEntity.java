package com.hcl.vms.core.model;

import com.hcl.vms.core.util.ValidationSupport;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Abstract base entity encapsulating shared identity and audit timestamps.
 *
 * <p>Demonstrates abstraction, inheritance, constructor overloading, and a polymorphic
 * {@link #entitySummary()} contract overridden by concrete domain subclasses.
 */
public abstract class BaseEntity implements Identifiable {

    private final long id;
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    protected BaseEntity(long id, String idFieldName) {
        this(id, idFieldName, LocalDateTime.now());
    }

    protected BaseEntity(long id, String idFieldName, LocalDateTime createdAt) {
        this.id = ValidationSupport.requirePositiveId(id, idFieldName);
        this.createdAt = ValidationSupport.requireNonNullValue(createdAt, "createdAt");
        this.updatedAt = this.createdAt;
    }

    @Override
    public long getId() {
        return id;
    }

    @Override
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    protected final void markUpdated() {
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Returns a safe, non-sensitive summary of the entity for audit and UI views.
     */
    public abstract String entitySummary();

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        BaseEntity other = (BaseEntity) o;
        return id == other.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(getClass(), id);
    }
}
