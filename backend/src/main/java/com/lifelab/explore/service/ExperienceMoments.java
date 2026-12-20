package com.lifelab.explore.service;

import com.lifelab.common.journey.Moment;
import com.lifelab.common.journey.MomentKind;
import com.lifelab.common.journey.MomentSource;
import com.lifelab.common.journey.MomentText;
import com.lifelab.explore.repository.ExperienceRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** A lived experience (a visited place, a trip, an activity) is a milestone, dated by its end day, or its start day. */
@Component
class ExperienceMoments implements MomentSource {

    private final ExperienceRepository experiences;

    ExperienceMoments(ExperienceRepository experiences) {
        this.experiences = experiences;
    }

    @Override
    public MomentKind kind() {
        return MomentKind.EXPERIENCE_VISITED;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Moment> latest(UUID ownerId, LocalDate from, LocalDate to, int limit) {
        return experiences.visitedBetween(ownerId, from, to, PageRequest.of(0, limit)).stream()
                .map(e -> new Moment(kind(), e.getId(), e.getDay(), e.getTitle(), MomentText.snippet(e.getLocation(), 200)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long count(UUID ownerId, LocalDate from, LocalDate to) {
        return experiences.countVisitedBetween(ownerId, from, to);
    }
}
