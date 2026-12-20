package com.lifelab.grow.service;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.common.exception.ConflictException;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.common.response.PageResponse;
import com.lifelab.grow.dto.GoalRequest;
import com.lifelab.grow.dto.GoalResponse;
import com.lifelab.grow.dto.GoalSummary;
import com.lifelab.grow.dto.MilestoneRequest;
import com.lifelab.grow.dto.MilestoneResponse;
import com.lifelab.grow.entity.Goal;
import com.lifelab.grow.entity.GoalMilestone;
import com.lifelab.grow.mapper.GrowMapper;
import com.lifelab.grow.model.GoalStatus;
import com.lifelab.grow.repository.GoalMilestoneRepository;
import com.lifelab.grow.repository.GoalRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Personal goals and the small steps towards them. Private to the owner; there is no sharing. */
@Service
public class GoalService {

    static final int MAX_MILESTONES = 50;
    private static final int MAX_PAGE_SIZE = 50;

    private final GoalRepository goals;
    private final GoalMilestoneRepository milestones;
    private final GrowDates dates;
    private final GrowMapper mapper;
    private final Clock clock;

    public GoalService(GoalRepository goals, GoalMilestoneRepository milestones, GrowDates dates, GrowMapper mapper, Clock clock) {
        this.goals = goals;
        this.milestones = milestones;
        this.dates = dates;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<GoalSummary> list(UUID ownerId, GoalStatus status, int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Order.desc("updatedAt"), Sort.Order.desc("id")));
        var found = status == null ? goals.findByOwnerId(ownerId, pageable) : goals.findByOwnerIdAndStatus(ownerId, status, pageable);
        Map<UUID, GoalMilestoneRepository.Counts> counts = countsFor(found.getContent());
        return PageResponse.from(found, g -> summary(g, counts.get(g.getId())));
    }

    @Transactional(readOnly = true)
    public GoalResponse get(UUID ownerId, UUID id) {
        return respond(owned(ownerId, id));
    }

    @Transactional
    public GoalResponse create(UUID ownerId, GoalRequest r) {
        Goal g = new Goal(ownerId, clean(r.title()).strip());
        apply(g, r);
        goals.saveAndFlush(g);
        return respond(g);
    }

    @Transactional
    public GoalResponse update(UUID ownerId, UUID id, GoalRequest r) {
        if (r.version() == null) {
            throw new BadRequestException(ErrorCode.VALIDATION_FAILED, "version is required");
        }
        Goal g = owned(ownerId, id);
        if (g.getVersion() != r.version()) {
            throw new ConflictException("This goal was changed somewhere else. Reload to see the latest version.");
        }
        apply(g, r);
        goals.saveAndFlush(g);
        return respond(g);
    }

    @Transactional
    public GoalResponse setStatus(UUID ownerId, UUID id, GoalStatus target) {
        Goal g = owned(ownerId, id);
        if (g.getStatus() != target) {
            g.setStatus(target);
            g.setAchievedOn(target == GoalStatus.ACHIEVED ? dates.serverToday() : null);
            goals.saveAndFlush(g);
        }
        return respond(g);
    }

    @Transactional
    public void delete(UUID ownerId, UUID id) {
        goals.delete(owned(ownerId, id));
    }

    // ---------- milestones ----------

    @Transactional
    public MilestoneResponse addMilestone(UUID ownerId, UUID goalId, MilestoneRequest r) {
        owned(ownerId, goalId);
        if (milestones.countByGoalId(goalId) >= MAX_MILESTONES) {
            throw new BusinessRuleException("A goal can have at most " + MAX_MILESTONES + " steps");
        }
        GoalMilestone m = new GoalMilestone(goalId, ownerId, milestones.maxPosition(goalId) + 1, clean(r.title()).strip());
        m.setDone(Boolean.TRUE.equals(r.done()), Instant.now(clock));
        milestones.saveAndFlush(m);
        return mapper.toResponse(m);
    }

    @Transactional
    public MilestoneResponse updateMilestone(UUID ownerId, UUID goalId, UUID milestoneId, MilestoneRequest r) {
        GoalMilestone m = milestone(ownerId, goalId, milestoneId);
        m.setTitle(clean(r.title()).strip());
        if (r.done() != null) {
            m.setDone(r.done(), Instant.now(clock));
        }
        milestones.saveAndFlush(m);
        return mapper.toResponse(m);
    }

    @Transactional
    public void deleteMilestone(UUID ownerId, UUID goalId, UUID milestoneId) {
        milestones.delete(milestone(ownerId, goalId, milestoneId));
    }

    // ---------- shared with the overview ----------

    @Transactional(readOnly = true)
    List<GoalSummary> summaries(List<Goal> found) {
        Map<UUID, GoalMilestoneRepository.Counts> counts = countsFor(found);
        return found.stream().map(g -> summary(g, counts.get(g.getId()))).toList();
    }

    // ---------- internals ----------

    private void apply(Goal g, GoalRequest r) {
        g.setTitle(clean(r.title()).strip());
        g.setDescription(blankToNull(r.description()));
        g.setCategory(blankToNull(r.category()));
        g.setTargetDate(r.targetDate());
        if (r.progressPercent() != null) {
            g.setProgressPercent(r.progressPercent().shortValue());
        }
    }

    private Goal owned(UUID ownerId, UUID id) {
        return goals.findByIdAndOwnerId(id, ownerId).orElseThrow(() -> ResourceNotFoundException.of("Goal"));
    }

    private GoalMilestone milestone(UUID ownerId, UUID goalId, UUID milestoneId) {
        return milestones.findByIdAndGoalIdAndOwnerId(milestoneId, goalId, ownerId)
                .orElseThrow(() -> ResourceNotFoundException.of("Step"));
    }

    private Map<UUID, GoalMilestoneRepository.Counts> countsFor(Collection<Goal> found) {
        Map<UUID, GoalMilestoneRepository.Counts> byGoal = new HashMap<>();
        if (!found.isEmpty()) {
            milestones.countsFor(found.stream().map(Goal::getId).toList()).forEach(c -> byGoal.put(c.getGoalId(), c));
        }
        return byGoal;
    }

    /** From the steps when there are any, 100 once achieved, otherwise the hand-set figure. */
    static int progress(Goal g, int total, int done) {
        if (g.getStatus() == GoalStatus.ACHIEVED) {
            return 100;
        }
        return total > 0 ? done * 100 / total : g.getProgressPercent();
    }

    private GoalSummary summary(Goal g, GoalMilestoneRepository.Counts c) {
        int total = c == null ? 0 : (int) c.getTotal();
        int done = c == null ? 0 : (int) c.getDone();
        return mapper.toSummary(g, progress(g, total, done), total, done);
    }

    private GoalResponse respond(Goal g) {
        List<GoalMilestone> steps = milestones.findAllByGoalIdOrderByPosition(g.getId());
        int done = (int) steps.stream().filter(GoalMilestone::isDone).count();
        return mapper.toResponse(g, progress(g, steps.size(), done), steps);
    }

    /** PostgreSQL text cannot hold NUL; strip it rather than fail with a 500. */
    private static String clean(String s) {
        return s == null ? "" : s.replace("\u0000", "");
    }

    private static String blankToNull(String s) {
        String c = clean(s).strip();
        return c.isEmpty() ? null : c;
    }
}
