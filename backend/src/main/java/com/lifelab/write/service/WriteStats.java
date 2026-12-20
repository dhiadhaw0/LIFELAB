package com.lifelab.write.service;

import com.lifelab.common.stats.Stat;
import com.lifelab.common.stats.StatsArea;
import com.lifelab.common.stats.StatsSource;
import com.lifelab.write.dto.PostStats;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class WriteStats implements StatsSource {

    private final PostService posts;

    WriteStats(PostService posts) {
        this.posts = posts;
    }

    @Override
    public StatsArea area() {
        return StatsArea.WRITE;
    }

    @Override
    public List<Stat> stats(UUID ownerId) {
        PostStats s = posts.stats(ownerId);
        return List.of(
                Stat.of("published", "Articles published", s.published()),
                Stat.of("unpublished", "Unpublished articles", s.articles() - s.published()),
                Stat.of("journal", "Journal entries", s.journalEntries()),
                Stat.of("words", "Words written", s.totalWords(), "words"));
    }
}
