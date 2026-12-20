package com.lifelab.read.model;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.ErrorCode;

/** Whitelist of sortable properties: client input never reaches a query as a raw property name. */
public enum BookSortField {
    UPDATED("updatedAt"), CREATED("createdAt"), TITLE("title"), AUTHOR("author"), RATING("rating");

    private final String property;

    BookSortField(String property) {
        this.property = property;
    }

    public String property() {
        return property;
    }

    public static BookSortField parse(String value) {
        if (value == null || value.isBlank()) {
            return UPDATED;
        }
        for (BookSortField f : values()) {
            if (f.name().equalsIgnoreCase(value.trim())) {
                return f;
            }
        }
        throw new BadRequestException(ErrorCode.BAD_REQUEST, "Unknown sort field; use updated, created, title, author or rating");
    }
}
