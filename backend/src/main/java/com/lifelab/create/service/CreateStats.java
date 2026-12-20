package com.lifelab.create.service;

import com.lifelab.common.stats.Stat;
import com.lifelab.common.stats.StatsArea;
import com.lifelab.common.stats.StatsSource;
import com.lifelab.create.dto.ProjectStats;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class CreateStats implements StatsSource {

    private final ProjectService projects;

    CreateStats(ProjectService projects) {
        this.projects = projects;
    }

    @Override
    public StatsArea area() {
        return StatsArea.CREATE;
    }

    @Override
    public List<Stat> stats(UUID ownerId) {
        ProjectStats s = projects.stats(ownerId);
        return List.of(
                Stat.of("completed", "Projects completed", s.completed()),
                Stat.of("completedThisYear", "Completed this year", s.completedThisYear()),
                Stat.of("inProgress", "In progress", s.inProgress()),
                Stat.of("photos", "Photos", s.photos()));
    }
}
