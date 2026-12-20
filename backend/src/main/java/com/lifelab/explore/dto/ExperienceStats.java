package com.lifelab.explore.dto;

import java.util.List;

public record ExperienceStats(
        long total,
        long wishlist,
        long planned,
        long done,
        long favorites,
        long visitedThisYear,
        long photos,
        List<ExperienceSummary> upcoming,
        List<ExperienceSummary> recent,
        List<MonthCount> visitedPerMonth,
        List<CategoryCount> categories) {
}
