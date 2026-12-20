package com.lifelab.write.service;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.write.dto.CategoryResponse;
import com.lifelab.write.entity.PostCategory;
import com.lifelab.write.repository.PostCategoryRepository;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** The categories never change at runtime (they are seeded by migration), so they are loaded once. */
@Component
public class CategoryCatalog {

    private final PostCategoryRepository repository;
    private volatile Catalog catalog;

    public CategoryCatalog(PostCategoryRepository repository) {
        this.repository = repository;
    }

    private record Catalog(List<PostCategory> ordered, Map<String, PostCategory> bySlug, Map<Short, PostCategory> byId) {
    }

    private Catalog load() {
        Catalog c = catalog;
        if (c == null) {
            List<PostCategory> all = repository.findAllByOrderBySortOrder();
            c = new Catalog(all,
                    all.stream().collect(Collectors.toUnmodifiableMap(PostCategory::getSlug, Function.identity())),
                    all.stream().collect(Collectors.toUnmodifiableMap(PostCategory::getId, Function.identity())));
            catalog = c;
        }
        return c;
    }

    public List<CategoryResponse> all() {
        return load().ordered().stream().map(CategoryCatalog::toResponse).toList();
    }

    /** Resolves a client-supplied slug to its id; null/blank means "no category". */
    public Short idOfSlug(String slug) {
        if (slug == null || slug.isBlank()) {
            return null;
        }
        PostCategory c = load().bySlug().get(slug.trim());
        if (c == null) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST, "Unknown category");
        }
        return c.getId();
    }

    public CategoryResponse toResponse(Short id) {
        return id == null ? null : toResponse(load().byId().get(id));
    }

    private static CategoryResponse toResponse(PostCategory c) {
        return c == null ? null : new CategoryResponse(c.getSlug(), c.getName());
    }
}
