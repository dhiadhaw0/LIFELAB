package com.lifelab.grow.service;

import com.lifelab.grow.dto.GrowOverview;
import com.lifelab.grow.dto.MoodResponse;
import com.lifelab.grow.entity.MoodEntry;
import com.lifelab.grow.mapper.GrowMapper;
import com.lifelab.grow.model.GoalStatus;
import com.lifelab.grow.model.JournalKind;
import com.lifelab.grow.repository.GoalRepository;
import com.lifelab.grow.repository.HabitLogRepository;
import com.lifelab.grow.repository.HabitRepository;
import com.lifelab.grow.repository.JournalRepository;
import com.lifelab.grow.repository.MoodRepository;
import com.lifelab.grow.repository.WeeklyObjectiveRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Today at a glance, for the Grow home and the dashboard. Counts and averages only; nothing is scored or judged. */
@Service
public class GrowOverviewService {

    private final GoalRepository goals;
    private final GoalService goalService;
    private final HabitRepository habits;
    private final HabitLogRepository habitLogs;
    private final WeeklyObjectiveRepository objectives;
    private final MoodRepository moods;
    private final JournalRepository journal;
    private final GrowDates dates;
    private final GrowMapper mapper;

    public GrowOverviewService(GoalRepository goals, GoalService goalService, HabitRepository habits, HabitLogRepository habitLogs,
            WeeklyObjectiveRepository objectives, MoodRepository moods, JournalRepository journal, GrowDates dates, GrowMapper mapper) {
        this.goals = goals;
        this.goalService = goalService;
        this.habits = habits;
        this.habitLogs = habitLogs;
        this.objectives = objectives;
        this.moods = moods;
        this.journal = journal;
        this.dates = dates;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public GrowOverview overview(UUID ownerId, LocalDate requestedToday) {
        LocalDate today = dates.today(requestedToday);
        LocalDate week = GrowDates.monday(today);

        List<MoodEntry> lastMonth = moods.findAllByOwnerIdAndEntryDateBetweenOrderByEntryDate(ownerId, today.minusDays(29), today);
        Double average = lastMonth.isEmpty() ? null
                : BigDecimal.valueOf(lastMonth.stream().mapToInt(MoodEntry::getMood).average().orElse(0))
                        .setScale(1, RoundingMode.HALF_UP).doubleValue();
        MoodResponse todayMood = lastMonth.stream().filter(m -> m.getEntryDate().equals(today)).findFirst().map(mapper::toResponse).orElse(null);
        List<MoodResponse> recent = lastMonth.stream().filter(m -> !m.getEntryDate().isBefore(today.minusDays(13)))
                .map(mapper::toResponse).toList();

        Map<JournalKind, Long> entries = new EnumMap<>(JournalKind.class);
        for (JournalKind k : JournalKind.values()) {
            entries.put(k, 0L);
        }
        journal.countByKind(ownerId, today.withDayOfMonth(1), today.withDayOfMonth(today.lengthOfMonth()))
                .forEach(c -> entries.put(c.getKind(), c.getCount()));

        return new GrowOverview(
                goals.countByOwnerIdAndStatus(ownerId, GoalStatus.ACTIVE),
                goals.countByOwnerIdAndStatusAndAchievedOnGreaterThanEqual(ownerId, GoalStatus.ACHIEVED, LocalDate.of(today.getYear(), 1, 1)),
                goalService.summaries(goals.activeFirst(ownerId, PageRequest.of(0, 3))),
                habits.countByOwnerIdAndArchivedFalse(ownerId),
                habitLogs.countActiveOn(ownerId, today),
                (int) objectives.countByOwnerIdAndWeekStartAndDoneTrue(ownerId, week),
                (int) objectives.countByOwnerIdAndWeekStart(ownerId, week),
                todayMood, average, recent, entries);
    }
}
