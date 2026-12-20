package com.lifelab.grow.repository;

import com.lifelab.grow.entity.JournalEntry;
import com.lifelab.grow.model.JournalKind;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/** Composable list filters. Every query is scoped to the owner first. */
public final class JournalSpecifications {

    private JournalSpecifications() {
    }

    public static Specification<JournalEntry> of(UUID ownerId, JournalKind kind, String query, LocalDate from, LocalDate to) {
        return (root, cq, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("ownerId"), ownerId));
            if (kind != null) {
                p.add(cb.equal(root.get("kind"), kind));
            }
            if (from != null) {
                p.add(cb.greaterThanOrEqualTo(root.<LocalDate>get("entryDate"), from));
            }
            if (to != null) {
                p.add(cb.lessThanOrEqualTo(root.<LocalDate>get("entryDate"), to));
            }
            if (query != null && !query.isBlank()) {
                String like = "%" + escapeLike(query.trim().toLowerCase(Locale.ROOT)) + "%";
                p.add(cb.or(
                        cb.like(cb.lower(cb.coalesce(root.<String>get("title"), "")), like, '\\'),
                        cb.like(cb.lower(root.get("content")), like, '\\')));
            }
            return cb.and(p.toArray(Predicate[]::new));
        };
    }

    /** User input is data: neutralise LIKE wildcards. */
    static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
