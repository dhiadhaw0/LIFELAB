package com.lifelab.write.repository;

import com.lifelab.write.entity.Post;
import com.lifelab.write.entity.Tag;
import com.lifelab.write.model.PostKind;
import com.lifelab.write.model.PostStatus;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/** Composable list filters. Every query is scoped to the author first. */
public final class PostSpecifications {

    private PostSpecifications() {
    }

    public static Specification<Post> of(UUID authorId, PostKind kind, PostStatus status, Short categoryId, Tag tag, String query) {
        return (root, cq, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("authorId"), authorId));
            if (kind != null) {
                p.add(cb.equal(root.get("kind"), kind));
            }
            if (status != null) {
                p.add(cb.equal(root.get("status"), status));
            }
            if (categoryId != null) {
                p.add(cb.equal(root.get("categoryId"), categoryId));
            }
            if (tag != null) {
                p.add(cb.isMember(tag, root.<Set<Tag>>get("tags")));
            }
            if (query != null && !query.isBlank()) {
                String like = "%" + escapeLike(query.trim().toLowerCase(Locale.ROOT)) + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like, '\\'),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("subtitle"), "")), like, '\\'),
                        cb.like(cb.lower(root.get("content")), like, '\\')));
            }
            return cb.and(p.toArray(Predicate[]::new));
        };
    }

    /** User input is data: neutralise LIKE wildcards so "100%" searches for the text, not a pattern. */
    static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
