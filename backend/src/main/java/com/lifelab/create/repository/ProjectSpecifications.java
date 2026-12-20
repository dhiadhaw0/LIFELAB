package com.lifelab.create.repository;

import com.lifelab.create.entity.Project;
import com.lifelab.create.model.Difficulty;
import com.lifelab.create.model.ProjectStatus;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/** Composable list filters. Every query is scoped to the owner first. */
public final class ProjectSpecifications {

    private ProjectSpecifications() {
    }

    public static Specification<Project> of(UUID ownerId, ProjectStatus status, String category, Difficulty difficulty, String query) {
        return (root, cq, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("ownerId"), ownerId));
            if (status != null) {
                p.add(cb.equal(root.get("status"), status));
            }
            if (difficulty != null) {
                p.add(cb.equal(root.get("difficulty"), difficulty));
            }
            if (category != null && !category.isBlank()) {
                p.add(cb.equal(cb.lower(root.get("category")), category.trim().toLowerCase(Locale.ROOT)));
            }
            if (query != null && !query.isBlank()) {
                String like = "%" + escapeLike(query.trim().toLowerCase(Locale.ROOT)) + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like, '\\'),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("description"), "")), like, '\\')));
            }
            return cb.and(p.toArray(Predicate[]::new));
        };
    }

    /** User input is data: neutralise LIKE wildcards. */
    static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
