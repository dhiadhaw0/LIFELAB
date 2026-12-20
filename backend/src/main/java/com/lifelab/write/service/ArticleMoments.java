package com.lifelab.write.service;

import com.lifelab.common.journey.Moment;
import com.lifelab.common.journey.MomentKind;
import com.lifelab.common.journey.MomentSource;
import com.lifelab.common.journey.MomentText;
import com.lifelab.write.repository.PostRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** A published article is a milestone on its author's timeline, dated by its publication day (UTC). Journal entries never are. */
@Component
class ArticleMoments implements MomentSource {

    private final PostRepository posts;

    ArticleMoments(PostRepository posts) {
        this.posts = posts;
    }

    @Override
    public MomentKind kind() {
        return MomentKind.ARTICLE_PUBLISHED;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Moment> latest(UUID ownerId, LocalDate from, LocalDate to, int limit) {
        return posts.publishedBetween(ownerId, start(from), endExclusive(to), PageRequest.of(0, limit)).stream()
                .map(p -> new Moment(kind(), p.getId(), p.getPublishedAt().atZone(ZoneOffset.UTC).toLocalDate(),
                        MomentText.orElse(p.getTitle(), "Untitled article"), MomentText.snippet(p.getSubtitle(), 200)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long count(UUID ownerId, LocalDate from, LocalDate to) {
        return posts.countPublishedBetween(ownerId, start(from), endExclusive(to));
    }

    private static Instant start(LocalDate d) {
        return d.atStartOfDay().toInstant(ZoneOffset.UTC);
    }

    private static Instant endExclusive(LocalDate d) {
        return d.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
    }
}
