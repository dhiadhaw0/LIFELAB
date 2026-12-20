package com.lifelab.create.service;

import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.create.entity.Project;
import com.lifelab.create.entity.ProjectStep;
import com.lifelab.create.model.ProjectStatus;
import com.lifelab.create.repository.ProjectStepRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * The rules tying a project's status, progress and dates together. They live in one place because the project itself
 * and its steps both change them. The database backs the invariants with CHECK constraints:
 * planned means 0%, completed means 100% with a completion date, and only a completed project has one.
 * Progress follows the steps as soon as there are any; before that it is set by hand.
 */
@Component
class ProjectLifecycle {

    private final ProjectStepRepository steps;
    private final Clock clock;

    ProjectLifecycle(ProjectStepRepository steps, Clock clock) {
        this.steps = steps;
        this.clock = clock;
    }

    /** Moves the project to {@code target}. {@code completedOn} is only used when completing (today when null). */
    void changeStatus(Project p, ProjectStatus target, LocalDate completedOn) {
        LocalDate today = LocalDate.now(clock);
        switch (target) {
            case PLANNED -> {
                if (steps.countByProjectIdAndDoneTrue(p.getId()) > 0) {
                    throw new BusinessRuleException("A project with finished steps cannot go back to planned; pause it instead");
                }
                p.setStatus(ProjectStatus.PLANNED);
                p.setProgressPercent((short) 0);
                p.setCompletedOn(null);
            }
            case IN_PROGRESS, PAUSED -> {
                p.setStatus(target);
                p.setCompletedOn(null);
                if (target == ProjectStatus.IN_PROGRESS) {
                    startNow(p, today);
                }
            }
            case COMPLETED -> complete(p, completedOn, today);
        }
    }

    private void complete(Project p, LocalDate completedOn, LocalDate today) {
        LocalDate date = completedOn != null ? completedOn : (p.getCompletedOn() != null ? p.getCompletedOn() : today);
        if (date.isAfter(today)) {
            throw new BusinessRuleException("The completion date cannot be in the future");
        }
        if (p.getStartDate() != null && date.isBefore(p.getStartDate())) {
            if (completedOn != null) {
                throw new BusinessRuleException("The completion date cannot be before the start date");
            }
            p.setStartDate(date); // finished the same day it was "planned" for: it started no later than it ended
        }
        Instant now = Instant.now(clock);
        List<ProjectStep> all = steps.findAllByProjectIdOrderByPositionAscCreatedAtAsc(p.getId());
        all.forEach(s -> s.setDone(true, now)); // a completed project has nothing left to do
        steps.flush();
        p.setStatus(ProjectStatus.COMPLETED);
        p.setProgressPercent((short) 100);
        p.setCompletedOn(date);
    }

    /** Recomputes progress after steps were added, removed or ticked, and moves the status along with it. */
    void onStepsChanged(Project p) {
        long total = steps.countByProjectId(p.getId());
        if (total == 0) {
            return; // nothing to follow any more: the current percentage stays and can be edited by hand
        }
        long done = steps.countByProjectIdAndDoneTrue(p.getId());
        int percent = ProjectProgress.percent(done, total);
        p.setProgressPercent((short) percent);
        if (p.getStatus() == ProjectStatus.PLANNED && done > 0) {
            p.setStatus(ProjectStatus.IN_PROGRESS);
            startNow(p, LocalDate.now(clock));
        } else if (p.getStatus() == ProjectStatus.COMPLETED && percent < 100) {
            p.setStatus(ProjectStatus.IN_PROGRESS); // a new or unticked step reopens the project
            p.setCompletedOn(null);
        }
    }

    /** Starting today. If the expected date is already behind us the start stays unset rather than contradict it. */
    private static void startNow(Project p, LocalDate today) {
        LocalDate start = p.getStartDate();
        if (start != null && !start.isAfter(today)) {
            return;
        }
        if (start == null && p.getTargetDate() != null && p.getTargetDate().isBefore(today)) {
            return;
        }
        p.setStartDate(today); // a start date in the future moves back to today (target >= start >= today still holds)
    }
}
