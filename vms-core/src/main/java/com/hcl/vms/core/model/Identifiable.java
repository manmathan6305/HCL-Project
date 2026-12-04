package com.hcl.vms.core.model;

import java.time.LocalDateTime;

/**
 * Contract for all identifiable domain entities with creation audit timestamps.
 */
public interface Identifiable {

    long getId();

    LocalDateTime getCreatedAt();
}
