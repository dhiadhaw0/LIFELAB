package com.lifelab.grow.service;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.common.exception.ConflictException;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.grow.dto.HabitRequest;
import com.lifelab.grow.dto.HabitResponse;
import com.lifelab.grow.entity.Habit;
import com.lifelab.grow.entity.HabitLog;
import com.lifelab.grow.repository.HabitLogRepository;
import com.lifelab.grow.repository.HabitRepository;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Daily habits and the days they were done. A day without a mark is just that: nothing is recorded as missed, and an
 * open today never counts against a streak.
 */
@Service
public class HabitService {

    static final int MAX_HABITS = 50;
    /** How far back a day can be marked, and how far back streaks are counted. */
    static final int HISTORY_DAYS = 366;

    private final HabitRepository habits;
    private final HabitLogRepository logs;
    private final GrowDates dates;

    public HabitService(HabitRepository habits, HabitLogRepository logs, GrowDates dates) {
        this.habits = habits;
        this.logs = logs;
        this.dates = dates;
    }

    @Transactional(readOnly = true)
    public List<HabitResponse> list(UUID ownerId, boolean archived, LocalDate requestedToday) {
        LocalDate today = dates.today(requestedToday);
        List<Habit> found = habits.findAllByOwnerIdAndArchivedOrderByCreatedAtAscIdAsc(ownerId, archived);
        Map<UUID, Set<LocalDate>> days = daysDone(found, today);
        return found.stream().map(h -> respond(h, days.getOrDefault(h.getId(), Set.of()), today)).toList();
    }

    @Transactional(readOnly = true)
    public HabitResponse get(UUID ownerId, UUID id, LocalDate requestedToday) {
        return respond(owned(ownerId, id), dates.today(requestedToday));
    }

    @Transactional
    public HabitResponse create(UUID ownerId, HabitRequest r, LocalDate requestedToday) {
        LocalDate today = dates.today(requestedToday);
        if (habits.countByOwnerId(ownerId) >= MAX_HABITS) {
            throw new BusinessRuleException("You can keep up to " + MAX_HABITS + " habits. Archive the ones you have outgrown.");
        }
        Habit h = new Habit(ownerId, clean(r.name()).strip());
        h.setDescription(blankToNull(r.description()));
        h.setTargetPerWeek((short) (r.targetPerWeek() == null ? 7 : r.targetPerWeek()));
        h.setArchived(Boolean.TRUE.equals(r.archived()));
        habits.saveAndFlush(h);
        return respond(h, today);
    }

    @Transactional
    public HabitResponse update(UUID ownerId, UUID id, HabitRequest r, LocalDate requestedToday) {
        LocalDate today = dates.today(requestedToday);
        if (r.version() == null) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "version is required");
        }
        Habit h = owned(ownerId, id);
        if (h.getVersion() != r.version()) {
            throw new ConflictException("This habit was changed somewhere else. Reload to see the latest version.");
        }
        h.setName(clean(r.name()).strip());
        h.setDescription(blankToNull(r.description()));
        if (r.targetPerWeek() != null) {
            h.setTargetPerWeek(r.targetPerWeek().shortValue());
        }
        if (r.archived() != null) {
            h.setArchived(r.archived());
        }
        habits.saveAndFlush(h);
        return respond(h, today);
    }

    @Transactional
    public void delete(UUID ownerId, UUID id) {
        habits.delete(owned(ownerId, id));
    }

    /** Marks a day as done. Marking a day that is already marked changes nothing. */
    @Transactional
    public HabitResponse log(UUID ownerId, UUID id, LocalDate date, LocalDate requestedToday) {
        LocalDate today = dates.today(requestedToday);
        Habit h = owned(ownerId, id);
        LocalDate day = date != null ? date : today;
        requireMarkable(h, day, today);
        if (logs.findByHabitIdAndLogDate(id, day).isEmpty()) {
            logs.saveAndFlush(new HabitLog(id, ownerId, day));
        }
        return respond(h, today);
    }

    /** Takes a mark off. A day that was never marked is left as it is. */
    @Transactional
    public HabitResponse unlog(UUID ownerId, UUID id, LocalDate date, LocalDate requestedToday) {
        LocalDate today = dates.today(requestedToday);
        Habit h = owned(ownerId, id);
        logs.findByHabitIdAndLogDate(id, date).ifPresent(logs::delete);
        logs.flush();
        return respond(h, today);
    }

    private void requireMarkable(Habit h, LocalDate day, LocalDate today) {
        if (h.isArchived()) {
            throw new BusinessRuleException("This habit is archived. Restore it to mark days again.");
        }
        dates.requireNotInFuture(day, "A day you mark");
        if (day.isBefore(today.minusDays(HISTORY_DAYS))) {
            throw new BusinessRuleException("That day is too far back to mark.");
        }
    }

    private Habit owned(UUID ownerId, UUID id) {
        return habits.findByIdAndOwnerId(id, ownerId).orElseThrow(() -> ResourceNotFoundException.of("Habit"));
    }

    private Map<UUID, Set<LocalDate>> daysDone(Collection<Habit> found, LocalDate today) {
        Map<UUID, Set<LocalDate>> byHabit = new HashMap<>();
        if (found.isEmpty()) {
            return byHabit;
        }
        List<UUID> ids = found.stream().map(Habit::getId).toList();
        for (HabitLog l : logs.findAllByHabitIdInAndLogDateGreaterThanEqual(ids, today.minusDays(HISTORY_DAYS))) {
            byHabit.computeIfAbsent(l.getHabitId(), k -> new HashSet<>()).add(l.getLogDate());
        }
        return byHabit;
    }

    private HabitResponse respond(Habit h, LocalDate today) {
        return respond(h, daysDone(List.of(h), today).getOrDefault(h.getId(), Set.of()), today);
    }

    static HabitResponse respond(Habit h, Set<LocalDate> done, LocalDate today) {
        LocalDate weekStart = GrowDates.monday(today);
        int weekCount = (int) done.stream().filter(d -> !d.isBefore(weekStart) && !d.isAfter(weekStart.plusDays(6))).count();
        int last30 = (int) done.stream().filter(d -> !d.isBefore(today.minusDays(29)) && !d.isAfter(today)).count();
        // An open today does not break the streak: count back from yesterday until today is marked.
        LocalDate cursor = done.contains(today) ? today : today.minusDays(1);
        int streak = 0;
        while (done.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        TreeSet<LocalDate> recent = new TreeSet<>();
        done.stream().filter(d -> !d.isBefore(today.minusDays(13)) && !d.isAfter(today)).forEach(recent::add);
        return new HabitResponse(h.getId(), h.getName(), h.getDescription(), h.getTargetPerWeek(), h.isArchived(), h.getVersion(),
                h.getCreatedAt(), done.contains(today), weekCount, streak, last30, List.copyOf(recent));
    }

    private static String clean(String s) {
        return s == null ? "" : s.replace("\u0000", "");
    }

    private static String blankToNull(String s) {
        String c = clean(s).strip();
        return c.isEmpty() ? null : c;
    }
}
