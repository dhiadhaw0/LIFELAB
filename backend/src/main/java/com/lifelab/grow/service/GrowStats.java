package com.lifelab.grow.service;

import com.lifelab.common.stats.Stat;
import com.lifelab.common.stats.StatsArea;
import com.lifelab.common.stats.StatsSource;
import com.lifelab.grow.model.GoalStatus;
import com.lifelab.grow.repository.GoalRepository;
import com.lifelab.grow.repository.HabitRepository;
import com.lifelab.grow.repository.JournalRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Goals, habits and the journal: counts only. Moods are never summarised here. */
@Component
class GrowStats implements StatsSource {

    private static final LocalDate EARLIEST = LocalDate.of(1900, 1, 1);
    private static final LocalDate LATEST = LocalDate.of(2100, 12, 31);

    private final GoalRepository goals;
    private final HabitRepository habits;
    private final JournalRepository journal;
    private final Clock clock;

    GrowStats(GoalRepository goals, HabitRepository habits, JournalRepository journal, Clock clock) {
        this.goals = goals;
        this.habits = habits;
        this.journal = journal;
        this.clock = clock;
    }

    @Override
    public StatsArea area() {
        return StatsArea.GROW;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Stat> stats(UUID ownerId) {
        LocalDate startOfYear = LocalDate.now(clock).withDayOfYear(1);
        long entries = journal.countByKind(ownerId, EARLIEST, LATEST).stream().mapToLong(k -> k.getCount()).sum();
        return List.of(
                Stat.of("achieved", "Goals achieved", goals.countByOwnerIdAndStatus(ownerId, GoalStatus.ACHIEVED)),
                Stat.of("achievedThisYear", "Achieved this year",
                        goals.countByOwnerIdAndStatusAndAchievedOnGreaterThanEqual(ownerId, GoalStatus.ACHIEVED, startOfYear)),
                Stat.of("activeGoals", "Goals in progress", goals.countByOwnerIdAndStatus(ownerId, GoalStatus.ACTIVE)),
                Stat.of("activeHabits", "Habits kept", habits.countByOwnerIdAndArchivedFalse(ownerId)),
                Stat.of("entries", "Journal entries", entries));
    }
}
