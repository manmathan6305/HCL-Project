package com.hcl.vms.core.repository;

import com.hcl.vms.core.model.BaseEntity;

import java.util.List;
import java.util.Optional;

/**
 * Generic CRUD contract using bounded type parameters so every stored entity
 * guarantees {@link BaseEntity} identity and comparable keys.
 *
 * @param <T>  domain entity type extending {@link BaseEntity}
 * @param <ID> comparable identifier type
 */
public interface CrudRepository<T extends BaseEntity, ID extends Comparable<ID>> {

    T save(T entity);

    Optional<T> findById(ID id);

    List<T> findAll();

    boolean existsById(ID id);

    boolean deleteById(ID id);

    long count();
}
