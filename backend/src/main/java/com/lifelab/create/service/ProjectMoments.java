package com.lifelab.create.service;

import com.lifelab.common.journey.Moment;
import com.lifelab.common.journey.MomentKind;
import com.lifelab.common.journey.MomentSource;
import com.lifelab.common.journey.MomentText;
import com.lifelab.create.repository.ProjectRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** A completed project is a milestone, dated by its completion day. */
@Component
class ProjectMoments implements MomentSource {

    private final ProjectRepository projects;

    ProjectMoments(ProjectRepository projects) {
        this.projects = projects;
    }

    @Override
    public MomentKind kind() {
        return MomentKind.PROJECT_COMPLETED;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Moment> latest(UUID ownerId, LocalDate from, LocalDate to, int limit) {
        return projects.completedBetween(ownerId, from, to, PageRequest.of(0, limit)).stream()
                .map(p -> new Moment(kind(), p.getId(), p.getCompletedOn(), p.getTitle(), MomentText.snippet(p.getCategory(), 200)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long count(UUID ownerId, LocalDate from, LocalDate to) {
        return projects.countCompletedBetween(ownerId, from, to);
    }
}
