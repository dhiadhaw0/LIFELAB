package com.lifelab.grow.service;

import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.grow.dto.ObjectiveRequest;
import com.lifelab.grow.dto.ObjectiveResponse;
import com.lifelab.grow.dto.WeekObjectives;
import com.lifelab.grow.entity.Goal;
import com.lifelab.grow.entity.WeeklyObjective;
import com.lifelab.grow.mapper.GrowMapper;
import com.lifelab.grow.repository.GoalRepository;
import com.lifelab.grow.repository.WeeklyObjectiveRepository;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What this week is for: a short list the user ticks off, optionally tied to a goal. */
@Service
public class ObjectiveService {

    static final int MAX_PER_WEEK = 50;

    private final WeeklyObjectiveRepository objectives;
    private final GoalRepository goals;
    private final GrowDates dates;
    private final GrowMapper mapper;

    public ObjectiveService(WeeklyObjectiveRepository objectives, GoalRepository goals, GrowDates dates, GrowMapper mapper) {
        this.objectives = objectives;
        this.goals = goals;
        this.dates = dates;
        this.mapper = mapper;
    }

    /** @param week any day of the wanted week; absent means the current one (from the caller's {@code today}) */
    @Transactional(readOnly = true)
    public WeekObjectives week(UUID ownerId, LocalDate week, LocalDate today) {
        LocalDate start = GrowDates.monday(week != null ? week : dates.today(today));
        List<WeeklyObjective> found = objectives.findAllByOwnerIdAndWeekStartOrderByCreatedAtAscIdAsc(ownerId, start);
        Map<UUID, String> titles = goalTitles(ownerId, found);
        List<ObjectiveResponse> items = found.stream().map(o -> mapper.toResponse(o, titles.get(o.getGoalId()))).toList();
        int done = (int) items.stream().filter(ObjectiveResponse::done).count();
        return new WeekObjectives(start, start.plusDays(6), done, items.size(), items);
    }

    @Transactional
    public ObjectiveResponse create(UUID ownerId, ObjectiveRequest r) {
        LocalDate start = GrowDates.monday(r.weekStart() != null ? r.weekStart() : dates.serverToday());
        requireRoom(ownerId, start);
        requireGoal(ownerId, r.goalId());
        WeeklyObjective o = new WeeklyObjective(ownerId, start, clean(r.title()).strip());
        o.setGoalId(r.goalId());
        o.setDone(Boolean.TRUE.equals(r.done()));
        objectives.saveAndFlush(o);
        return respond(ownerId, o);
    }

    @Transactional
    public ObjectiveResponse update(UUID ownerId, UUID id, ObjectiveRequest r) {
        WeeklyObjective o = owned(ownerId, id);
        requireGoal(ownerId, r.goalId());
        if (r.weekStart() != null) {
            LocalDate start = GrowDates.monday(r.weekStart());
            if (!start.equals(o.getWeekStart())) {
                requireRoom(ownerId, start);
                o.setWeekStart(start);
            }
        }
        o.setTitle(clean(r.title()).strip());
        o.setGoalId(r.goalId());
        if (r.done() != null) {
            o.setDone(r.done());
        }
        objectives.saveAndFlush(o);
        return respond(ownerId, o);
    }

    @Transactional
    public void delete(UUID ownerId, UUID id) {
        objectives.delete(owned(ownerId, id));
    }

    private WeeklyObjective owned(UUID ownerId, UUID id) {
        return objectives.findByIdAndOwnerId(id, ownerId).orElseThrow(() -> ResourceNotFoundException.of("Objective"));
    }

    private void requireRoom(UUID ownerId, LocalDate start) {
        if (objectives.countByOwnerIdAndWeekStart(ownerId, start) >= MAX_PER_WEEK) {
            throw new BusinessRuleException("A week can have at most " + MAX_PER_WEEK + " objectives. Keep it to what matters.");
        }
    }

    /** A goal in a request must be the caller's own; anything else is indistinguishable from a goal that does not exist. */
    private void requireGoal(UUID ownerId, UUID goalId) {
        if (goalId != null) {
            goals.findByIdAndOwnerId(goalId, ownerId).orElseThrow(() -> ResourceNotFoundException.of("Goal"));
        }
    }

    private Map<UUID, String> goalTitles(UUID ownerId, List<WeeklyObjective> found) {
        List<UUID> ids = found.stream().map(WeeklyObjective::getGoalId).filter(Objects::nonNull).distinct().toList();
        Map<UUID, String> titles = new HashMap<>();
        if (!ids.isEmpty()) {
            for (Goal g : goals.findAllById(ids)) {
                if (g.getOwnerId().equals(ownerId)) {
                    titles.put(g.getId(), g.getTitle());
                }
            }
        }
        return titles;
    }

    private ObjectiveResponse respond(UUID ownerId, WeeklyObjective o) {
        return mapper.toResponse(o, goalTitles(ownerId, List.of(o)).get(o.getGoalId()));
    }

    private static String clean(String s) {
        return s == null ? "" : s.replace("\u0000", "");
    }
}
