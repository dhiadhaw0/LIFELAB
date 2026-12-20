package com.lifelab.explore.repository;

import com.lifelab.explore.entity.Experience;
import com.lifelab.explore.model.ExperienceKind;
import com.lifelab.explore.model.ExperienceStatus;
import com.lifelab.explore.model.Visibility;
import com.lifelab.explore.model.ExperienceSortField;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/** Composable list filters. Every query is scoped to the owner first. */
public final class ExperienceSpecifications {

    private ExperienceSpecifications() {
    }

    public static Specification<Experience> of(UUID ownerId, ExperienceStatus status, ExperienceKind kind, String category,
            Boolean favorite, Visibility visibility, String query) {
        return (root, cq, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("ownerId"), ownerId));
            if (status != null) {
                p.add(cb.equal(root.get("status"), status));
            }
            if (kind != null) {
                p.add(cb.equal(root.get("kind"), kind));
            }
            if (visibility != null) {
                p.add(cb.equal(root.get("visibility"), visibility));
            }
            if (favorite != null) {
                p.add(cb.equal(root.get("favorite"), favorite));
            }
            if (category != null && !category.isBlank()) {
                p.add(cb.equal(cb.lower(root.get("category")), category.trim().toLowerCase(Locale.ROOT)));
            }
            if (query != null && !query.isBlank()) {
                String like = "%" + escapeLike(query.trim().toLowerCase(Locale.ROOT)) + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like, '\\'),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("location"), "")), like, '\\'),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("description"), "")), like, '\\')));
            }
            return cb.and(p.toArray(Predicate[]::new));
        };
    }

    /**
     * The ordering of a listing. It is part of the specification because Spring Data cannot express "empty values last"
     * through a Pageable on criteria queries. The id is the final tie-breaker so paging is stable. The count query that
     * Spring derives from the same specification must stay unordered.
     */
    public static Specification<Experience> orderedBy(ExperienceSortField field, boolean ascending) {
        return (root, cq, cb) -> {
            if (cq != null && cq.getResultType() != Long.class && cq.getResultType() != long.class) {
                List<Order> order = new ArrayList<>();
                if (field.nullable()) {
                    order.add(cb.asc(cb.selectCase().when(cb.isNull(root.get(field.property())), 1).otherwise(0)));
                }
                order.add(ascending ? cb.asc(root.get(field.property())) : cb.desc(root.get(field.property())));
                order.add(cb.desc(root.get("id")));
                cq.orderBy(order);
            }
            return null;
        };
    }

    /** User input is data: neutralise LIKE wildcards. */
    static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
