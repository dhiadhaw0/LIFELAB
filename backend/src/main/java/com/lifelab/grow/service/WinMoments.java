package com.lifelab.grow.service;

import com.lifelab.common.journey.Moment;
import com.lifelab.common.journey.MomentKind;
import com.lifelab.common.journey.MomentSource;
import com.lifelab.common.journey.MomentText;
import com.lifelab.grow.repository.JournalRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * A daily achievement written in the Grow journal is a small win worth remembering. Reflections, gratitude, activities
 * and moods are never put on the timeline: they stay in Grow.
 */
@Component
class WinMoments implements MomentSource {

    private final JournalRepository journal;

    WinMoments(JournalRepository journal) {
        this.journal = journal;
    }

    @Override
    public MomentKind kind() {
        return MomentKind.WIN_NOTED;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Moment> latest(UUID ownerId, LocalDate from, LocalDate to, int limit) {
        return journal.winsBetween(ownerId, from, to, PageRequest.of(0, limit)).stream()
                .map(e -> {
                    String title = MomentText.snippet(e.getTitle(), 120);
                    return new Moment(kind(), e.getId(), e.getEntryDate(), title != null ? title : MomentText.snippet(e.getContent(), 120),
                            title != null ? MomentText.snippet(e.getContent(), 200) : null);
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long count(UUID ownerId, LocalDate from, LocalDate to) {
        return journal.countWinsBetween(ownerId, from, to);
    }
}
