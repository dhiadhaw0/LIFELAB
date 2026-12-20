package com.lifelab.explore.service;

import com.lifelab.common.stats.Stat;
import com.lifelab.common.stats.StatsArea;
import com.lifelab.common.stats.StatsSource;
import com.lifelab.explore.dto.ExperienceStats;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class ExploreStats implements StatsSource {

    private final ExperienceService experiences;

    ExploreStats(ExperienceService experiences) {
        this.experiences = experiences;
    }

    @Override
    public StatsArea area() {
        return StatsArea.EXPLORE;
    }

    @Override
    public List<Stat> stats(UUID ownerId) {
        ExperienceStats s = experiences.stats(ownerId);
        return List.of(
                Stat.of("done", "Experiences lived", s.done()),
                Stat.of("visitedThisYear", "Lived this year", s.visitedThisYear()),
                Stat.of("wishlist", "On the wishlist", s.wishlist()),
                Stat.of("favorites", "Favourites", s.favorites()),
                Stat.of("photos", "Photos", s.photos()));
    }
}
