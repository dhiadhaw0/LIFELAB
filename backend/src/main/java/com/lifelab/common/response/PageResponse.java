package com.lifelab.common.response;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/** Stable, framework-independent pagination envelope for list endpoints. */
public record PageResponse<T>(
        List<T> items,
        int page,
        int size,
        long totalItems,
        int totalPages,
        boolean last) {

    /** The same page without the entries a mapper chose to drop (returned null); the totals are left as they were. */
    public PageResponse<T> withoutNulls() {
        return new PageResponse<>(items.stream().filter(java.util.Objects::nonNull).toList(), page, size, totalItems, totalPages, last);
    }

    public static <E, T> PageResponse<T> from(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast());
    }
}
