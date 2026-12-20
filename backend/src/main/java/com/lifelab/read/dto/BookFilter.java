package com.lifelab.read.dto;

import com.lifelab.read.model.BookStatus;

/** Optional criteria for listing the caller's own books; null means "any". */
public record BookFilter(BookStatus status, String category, String query, Integer minRating) {
}
