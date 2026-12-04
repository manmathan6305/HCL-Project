package com.hcl.vms.core.repository;

import com.hcl.vms.core.exception.ResourceNotFoundException;
import com.hcl.vms.core.model.BaseEntity;
import com.hcl.vms.core.util.ValidationSupport;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Thread-safe in-memory {@link CrudRepository} demonstrating bounded generics and PECS wildcards
 * ({@code ? extends T} for producers, {@code ? super T} for consumers).
 */
public class InMemoryRepository<T extends BaseEntity, ID extends Comparable<ID>>
        implements CrudRepository<T, ID> {

    private final Map<ID, T> store = Collections.synchronizedMap(new LinkedHashMap<>());
    private final Function<T, ID> idExtractor;
    private final String entityName;

    public InMemoryRepository(String entityName, Function<T, ID> idExtractor) {
        this.entityName = ValidationSupport.requireNonBlank(entityName, "entityName", 60);
        this.idExtractor = ValidationSupport.requireNonNullValue(idExtractor, "idExtractor");
    }

    @Override
    public T save(T entity) {
        ValidationSupport.requireNonNullValue(entity, "entity");
        ID id = ValidationSupport.requireNonNullValue(idExtractor.apply(entity), "entityId");
        store.put(id, entity);
        return entity;
    }

    /**
     * Producer-extends wildcard: accepts any subtype collection of {@code T}.
     */
    public List<T> saveAll(Iterable<? extends T> entities) {
        ValidationSupport.requireNonNullValue(entities, "entities");
        List<T> saved = new ArrayList<>();
        for (T entity : entities) {
            saved.add(save(entity));
        }
        return saved;
    }

    @Override
    public Optional<T> findById(ID id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(store.get(id));
    }

    public T findByIdOrThrow(ID id) {
        return findById(id).orElseThrow(() -> new ResourceNotFoundException(entityName, id));
    }

    @Override
    public List<T> findAll() {
        synchronized (store) {
            return List.copyOf(store.values());
        }
    }

    /**
     * Consumer-super wildcard: exports matching records into any supertype destination collection.
     */
    public int exportMatchingTo(Predicate<? super T> filter, Collection<? super T> destination) {
        ValidationSupport.requireNonNullValue(filter, "filter");
        ValidationSupport.requireNonNullValue(destination, "destination");
        int exported = 0;
        synchronized (store) {
            for (T item : store.values()) {
                if (filter.test(item)) {
                    destination.add(item);
                    exported++;
                }
            }
        }
        return exported;
    }

    @Override
    public boolean existsById(ID id) {
        return id != null && store.containsKey(id);
    }

    @Override
    public boolean deleteById(ID id) {
        return id != null && store.remove(id) != null;
    }

    @Override
    public long count() {
        return store.size();
    }
}
