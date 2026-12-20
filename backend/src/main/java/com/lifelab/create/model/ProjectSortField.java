package com.lifelab.create.model;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.ErrorCode;

/** Whitelist of sortable properties: client input never reaches a query as a raw property name. */
public enum ProjectSortField {
    UPDATED("updatedAt"), CREATED("createdAt"), TITLE("title"), TARGET("targetDate"), PROGRESS("progressPercent");

    private final String property;

    ProjectSortField(String property) {
        this.property = property;
    }

    public String property() {
        return property;
    }

    public static ProjectSortField parse(String value) {
        if (value == null || value.isBlank()) {
            return UPDATED;
        }
        for (ProjectSortField f : values()) {
            if (f.name().equalsIgnoreCase(value.trim())) {
                return f;
            }
        }
        throw new BadRequestException(ErrorCode.BAD_REQUEST, "Unknown sort field; use updated, created, title, target or progress");
    }
}
