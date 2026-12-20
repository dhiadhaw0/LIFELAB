package com.lifelab.grow.dto;

import com.lifelab.grow.model.JournalKind;
import java.util.List;
import java.util.Map;

/**
 * Today at a glance. {@code moodAverage30} is the mean mood of the check-ins in the last 30 days (null without any).
 * {@code entriesThisMonth} counts the journal entries dated in the current month, per kind.
 */
public record GrowOverview(
        long activeGoals,
        long achievedThisYear,
        List<GoalSummary> topGoals,
        long activeHabits,
        long habitsDoneToday,
        int weekObjectivesDone,
        int weekObjectivesTotal,
        MoodResponse todayMood,
        Double moodAverage30,
        List<MoodResponse> recentMood,
        Map<JournalKind, Long> entriesThisMonth) {
}
