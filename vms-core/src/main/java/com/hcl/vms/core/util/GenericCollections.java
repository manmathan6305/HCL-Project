package com.hcl.vms.core.util;

import com.hcl.vms.core.model.BaseEntity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Reusable generic helper methods using bounded type parameters and wildcards.
 */
public final class GenericCollections {

    private GenericCollections() {
        throw new UnsupportedOperationException("GenericCollections utility class cannot be instantiated");
    }

    public static <T extends BaseEntity> List<T> filterAndSort(
            Collection<? extends T> source,
            Predicate<? super T> predicate,
            Comparator<? super T> comparator) {
        ValidationSupport.requireNonNullValue(source, "source");
        ValidationSupport.requireNonNullValue(predicate, "predicate");
        ValidationSupport.requireNonNullValue(comparator, "comparator");

        List<T> result = new ArrayList<>();
        for (T item : source) {
            if (predicate.test(item)) {
                result.add(item);
            }
        }
        result.sort(comparator);
        return result;
    }

    public static <T, K> Map<K, List<T>> groupByKey(
            Collection<? extends T> source,
            Function<? super T, ? extends K> keyExtractor) {
        ValidationSupport.requireNonNullValue(source, "source");
        ValidationSupport.requireNonNullValue(keyExtractor, "keyExtractor");

        Map<K, List<T>> grouped = new LinkedHashMap<>();
        for (T item : source) {
            K key = keyExtractor.apply(item);
            grouped.computeIfAbsent(key, ignored -> new ArrayList<>()).add(item);
        }
        return grouped;
    }

    public static <T> Optional<T> findFirstMatching(
            Collection<? extends T> source,
            Predicate<? super T> predicate) {
        ValidationSupport.requireNonNullValue(source, "source");
        ValidationSupport.requireNonNullValue(predicate, "predicate");

        for (T item : source) {
            if (predicate.test(item)) {
                return Optional.of(item);
            }
        }
        return Optional.empty();
    }
}
