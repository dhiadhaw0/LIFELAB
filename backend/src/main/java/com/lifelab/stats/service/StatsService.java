package com.lifelab.stats.service;

import com.lifelab.common.stats.StatsSource;
import com.lifelab.stats.dto.StatsResponse;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Personal statistics, gathered from the modules' own data ({@link StatsSource}) when asked; nothing is stored. */
@Service
public class StatsService {

    private final List<StatsSource> sources;

    public StatsService(List<StatsSource> sources) {
        this.sources = sources;
    }

    public StatsResponse overview(UUID ownerId) {
        return new StatsResponse(sources.stream()
                .sorted(Comparator.comparing(StatsSource::area))
                .map(s -> new StatsResponse.Section(s.area(), s.stats(ownerId)))
                .toList());
    }
}
