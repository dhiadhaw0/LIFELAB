package com.lifelab.inspire.service;

import com.lifelab.common.stats.Stat;
import com.lifelab.common.stats.StatsArea;
import com.lifelab.common.stats.StatsSource;
import com.lifelab.inspire.model.ChallengeStatus;
import com.lifelab.inspire.model.IdeaStatus;
import com.lifelab.inspire.repository.ChallengeDayRepository;
import com.lifelab.inspire.repository.ChallengeRepository;
import com.lifelab.inspire.repository.IdeaRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class InspireStats implements StatsSource {

    private final IdeaRepository ideas;
    private final ChallengeRepository challenges;
    private final ChallengeDayRepository days;

    InspireStats(IdeaRepository ideas, ChallengeRepository challenges, ChallengeDayRepository days) {
        this.ideas = ideas;
        this.challenges = challenges;
        this.days = days;
    }

    @Override
    public StatsArea area() {
        return StatsArea.INSPIRE;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Stat> stats(UUID ownerId) {
        return List.of(
                Stat.of("ideas", "Ideas kept", ideas.countByOwnerId(ownerId)),
                Stat.of("ideasDone", "Ideas made real", ideas.countByOwnerIdAndStatus(ownerId, IdeaStatus.DONE)),
                Stat.of("challengesCompleted", "Challenges completed", challenges.countByOwnerIdAndStatus(ownerId, ChallengeStatus.COMPLETED)),
                Stat.of("challengesActive", "Challenges going", challenges.countByOwnerIdAndStatus(ownerId, ChallengeStatus.ACTIVE)),
                Stat.of("challengeDays", "Challenge days done", days.countByOwnerId(ownerId)));
    }
}
