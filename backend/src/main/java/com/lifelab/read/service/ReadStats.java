package com.lifelab.read.service;

import com.lifelab.common.stats.Stat;
import com.lifelab.common.stats.StatsArea;
import com.lifelab.common.stats.StatsSource;
import com.lifelab.read.dto.ReadingStats;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class ReadStats implements StatsSource {

    private final BookService books;

    ReadStats(BookService books) {
        this.books = books;
    }

    @Override
    public StatsArea area() {
        return StatsArea.READ;
    }

    @Override
    public List<Stat> stats(UUID ownerId) {
        ReadingStats s = books.stats(ownerId);
        List<Stat> out = new ArrayList<>(List.of(
                Stat.of("completed", "Books finished", s.completed()),
                Stat.of("completedThisYear", "Finished this year", s.completedThisYear()),
                Stat.of("reading", "Reading now", s.reading()),
                Stat.of("pages", "Pages read", s.totalPagesRead(), "pages"),
                Stat.of("notes", "Notes", s.notes()),
                Stat.of("quotes", "Quotes", s.quotes())));
        if (s.averageRating() != null) {
            out.add(new Stat("rating", "Average rating", Math.round(s.averageRating() * 10) / 10.0, "/ 5"));
        }
        return out;
    }
}
