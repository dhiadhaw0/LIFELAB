package com.lifelab.explore.model;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.ErrorCode;

/** Whitelist of sortable properties: client input never reaches a query as a raw property name. */
public enum ExperienceSortField {
    UPDATED("updatedAt", false), CREATED("createdAt", false), TITLE("title", false), DATE("startDate", true), RATING("rating", true);

    private final String property;
    private final boolean nullable;

    ExperienceSortField(String property, boolean nullable) {
        this.property = property;
        this.nullable = nullable;
    }

    public String property() {
        return property;
    }

    /** Whether the column can be empty, in which case empty values are listed last in either direction. */
    public boolean nullable() {
        return nullable;
    }

    public static ExperienceSortField parse(String value) {
        if (value == null || value.isBlank()) {
            return UPDATED;
        }
        for (ExperienceSortField f : values()) {
            if (f.name().equalsIgnoreCase(value.trim())) {
                return f;
            }
        }
        throw new BadRequestException(ErrorCode.BAD_REQUEST, "Unknown sort field; use updated, created, title, date or rating");
    }
}
