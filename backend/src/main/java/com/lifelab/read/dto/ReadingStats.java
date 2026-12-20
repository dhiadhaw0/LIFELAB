package com.lifelab.read.dto;

import java.util.List;

/** Everything the reading dashboard shows, computed in one call. */
public record ReadingStats(
        long totalBooks,
        long planned,
        long reading,
        long completed,
        long totalPagesRead,
        long pagesLast30Days,
        long completedThisYear,
        Double averageRating,
        long notes,
        long quotes,
        long unreadLinks,
        List<BookSummary> readingNow,
        List<MonthCount> completedPerMonth,
        List<CategoryCount> categories) {
}
