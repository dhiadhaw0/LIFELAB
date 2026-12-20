package com.lifelab.read.repository;

import com.lifelab.read.entity.SavedLink;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class SavedLinkSpecifications {

    private SavedLinkSpecifications() {
    }

    public static Specification<SavedLink> of(UUID ownerId, Boolean read, String query) {
        return (root, cq, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("ownerId"), ownerId));
            if (read != null) {
                p.add(cb.equal(root.get("read"), read));
            }
            if (query != null && !query.isBlank()) {
                String like = "%" + BookSpecifications.escapeLike(query.trim().toLowerCase(Locale.ROOT)) + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like, '\\'),
                        cb.like(cb.lower(root.get("url")), like, '\\'),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("note"), "")), like, '\\')));
            }
            return cb.and(p.toArray(Predicate[]::new));
        };
    }
}
