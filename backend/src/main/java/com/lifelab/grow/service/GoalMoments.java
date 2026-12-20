package com.lifelab.grow.service;

import com.lifelab.common.journey.Moment;
import com.lifelab.common.journey.MomentKind;
import com.lifelab.common.journey.MomentSource;
import com.lifelab.common.journey.MomentText;
import com.lifelab.grow.repository.GoalRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** An achieved goal is a milestone, dated by the day it was achieved. Paused and let-go goals are never shown. */
@Component
class GoalMoments implements MomentSource {

    private final GoalRepository goals;

    GoalMoments(GoalRepository goals) {
        this.goals = goals;
    }

    @Override
    public MomentKind kind() {
        return MomentKind.GOAL_ACHIEVED;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Moment> latest(UUID ownerId, LocalDate from, LocalDate to, int limit) {
        return goals.achievedBetween(ownerId, from, to, PageRequest.of(0, limit)).stream()
                .map(g -> new Moment(kind(), g.getId(), g.getAchievedOn(), g.getTitle(), MomentText.snippet(g.getCategory(), 200)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long count(UUID ownerId, LocalDate from, LocalDate to) {
        return goals.countAchievedBetween(ownerId, from, to);
    }
}
