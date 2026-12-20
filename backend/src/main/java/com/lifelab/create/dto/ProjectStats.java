package com.lifelab.create.dto;

import java.util.List;

public record ProjectStats(
        long total,
        long planned,
        long inProgress,
        long paused,
        long completed,
        long completedThisYear,
        long photos,
        List<ProjectSummary> active,
        List<MonthCount> completedPerMonth,
        List<CategoryCount> categories) {
}
