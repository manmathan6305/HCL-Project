package com.hcl.vms.core.repository;

import com.hcl.vms.core.collection.VisitComparators;
import com.hcl.vms.core.enums.VisitType;
import com.hcl.vms.core.exception.ResourceNotFoundException;
import com.hcl.vms.core.memory.VisitorIdRetentionBuffer;
import com.hcl.vms.core.model.BaseEntity;
import com.hcl.vms.core.model.User;
import com.hcl.vms.core.model.Visit;
import com.hcl.vms.core.role.AdminUser;
import com.hcl.vms.core.role.HostEmployee;
import com.hcl.vms.core.util.GenericCollections;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GenericsAndMemoryTest {

    @Test
    void shouldSupportBoundedCrudAndPecsWildcards() {
        InMemoryRepository<User, Long> userRepo = new InMemoryRepository<>("User", BaseEntity::getId);
        List<HostEmployee> hosts = List.of(
                new HostEmployee(101L, "Priya Host", "priya@hcl.com", "9876543210", "Eng", "EMP-1"),
                new HostEmployee(102L, "Raj Host", "raj@hcl.com", "9876543211", "Ops", "EMP-2"));
        AdminUser admin = new AdminUser(1L, "Kavya Admin", "kavya@hcl.com", "9876543212");

        // Producer-extends (? extends User) accepts List<HostEmployee>
        userRepo.saveAll(hosts);
        userRepo.save(admin);
        assertEquals(3L, userRepo.count());
        assertTrue(userRepo.existsById(101L));

        // Consumer-super (? super User) writes into List<BaseEntity>
        List<BaseEntity> exported = new ArrayList<>();
        int count = userRepo.exportMatchingTo(User::isActive, exported);
        assertEquals(3, count);
        assertEquals(3, exported.size());

        assertTrue(userRepo.deleteById(102L));
        assertThrows(ResourceNotFoundException.class, () -> userRepo.findByIdOrThrow(102L));
    }

    @Test
    void shouldExecuteReusableGenericCollectionMethods() {
        LocalDateTime t1 = LocalDateTime.of(2026, 12, 4, 10, 0);
        LocalDateTime t2 = LocalDateTime.of(2026, 12, 4, 14, 0);
        List<Visit> visits = List.of(
                new Visit(2L, 10L, 101L, "Second", VisitType.PRE_REGISTERED, t2, t2.plusHours(1), 101L),
                new Visit(1L, 10L, 101L, "First", VisitType.WALK_IN, t1, t1.plusHours(1), 201L));

        List<Visit> preRegSorted = GenericCollections.filterAndSort(
                visits,
                v -> v.getVisitType() == VisitType.PRE_REGISTERED,
                VisitComparators.BY_SCHEDULE_ASC);
        assertEquals(1, preRegSorted.size());
        assertEquals(2L, preRegSorted.get(0).getId());

        Map<VisitType, List<Visit>> byType = GenericCollections.groupByKey(visits, Visit::getVisitType);
        assertEquals(1, byType.get(VisitType.WALK_IN).size());
        assertEquals(1, byType.get(VisitType.PRE_REGISTERED).size());

        assertTrue(GenericCollections.findFirstMatching(visits, v -> v.getId() == 1L).isPresent());
    }

    @Test
    void shouldEnforceBoundedCapacityAndThirtyDayMemoryPurge() {
        VisitorIdRetentionBuffer buffer = new VisitorIdRetentionBuffer(2);
        LocalDateTime day0 = LocalDateTime.of(2026, 11, 1, 9, 0);

        buffer.store(1L, new byte[1024], day0);
        buffer.store(2L, new byte[2048], day0.plusDays(10));
        assertEquals(2, buffer.currentCount());
        assertEquals(3072L, buffer.totalRetainedBytes());

        // Bounded eviction removes oldest entry (1L) when storing 3L
        buffer.store(3L, new byte[512], day0.plusDays(25));
        assertEquals(2, buffer.currentCount());
        assertFalse(buffer.containsImage(1L));
        assertEquals(2560L, buffer.totalRetainedBytes());

        // At day0 + 40 days, entry 2L (captured day0+10, expired on day0+40) is purged; 3L (day0+25) remains
        int purged = buffer.purgeExpiredImages(day0.plusDays(40));
        assertEquals(1, purged);
        assertFalse(buffer.containsImage(2L));
        assertTrue(buffer.containsImage(3L));
        assertEquals(512L, buffer.totalRetainedBytes());
    }
}
