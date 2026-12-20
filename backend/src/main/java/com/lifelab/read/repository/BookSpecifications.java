package com.lifelab.read.repository;

import com.lifelab.read.entity.Book;
import com.lifelab.read.model.BookStatus;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/** Composable list filters. Every query is scoped to the owner first. */
public final class BookSpecifications {

    private BookSpecifications() {
    }

    public static Specification<Book> of(UUID ownerId, BookStatus status, String category, String query, Integer minRating) {
        return (root, cq, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("ownerId"), ownerId));
            if (status != null) {
                p.add(cb.equal(root.get("status"), status));
            }
            if (category != null && !category.isBlank()) {
                p.add(cb.equal(cb.lower(root.get("category")), category.trim().toLowerCase(Locale.ROOT)));
            }
            if (minRating != null) {
                p.add(cb.greaterThanOrEqualTo(root.<Short>get("rating"), minRating.shortValue()));
            }
            if (query != null && !query.isBlank()) {
                String like = "%" + escapeLike(query.trim().toLowerCase(Locale.ROOT)) + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like, '\\'),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("author"), "")), like, '\\')));
            }
            return cb.and(p.toArray(Predicate[]::new));
        };
    }

    /** User input is data: neutralise LIKE wildcards. */
    static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
