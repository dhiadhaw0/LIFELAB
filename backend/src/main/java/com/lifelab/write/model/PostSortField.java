package com.lifelab.write.model;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.ErrorCode;

/** Whitelist of sortable properties: client input never reaches a query as a raw property name. */
public enum PostSortField {
    UPDATED("updatedAt"), CREATED("createdAt"), PUBLISHED("publishedAt"), TITLE("title");

    private final String property;

    PostSortField(String property) {
        this.property = property;
    }

    public String property() {
        return property;
    }

    public static PostSortField parse(String value) {
        if (value == null || value.isBlank()) {
            return UPDATED;
        }
        for (PostSortField f : values()) {
            if (f.name().equalsIgnoreCase(value.trim())) {
                return f;
            }
        }
        throw new BadRequestException(ErrorCode.BAD_REQUEST, "Unknown sort field; use updated, created, published or title");
    }
}
