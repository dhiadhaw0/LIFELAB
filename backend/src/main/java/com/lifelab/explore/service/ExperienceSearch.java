package com.lifelab.explore.service;

import com.lifelab.common.search.SearchHit;
import com.lifelab.common.search.SearchKind;
import com.lifelab.common.search.SearchSource;
import com.lifelab.common.search.SearchTerms;
import com.lifelab.explore.repository.ExperienceRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** A person's own experiences, public or not: this is their search, not the public one. */
@Component
class ExperienceSearch implements SearchSource {

    private final ExperienceRepository experiences;

    ExperienceSearch(ExperienceRepository experiences) {
        this.experiences = experiences;
    }

    @Override
    public SearchKind.Module module() {
        return SearchKind.Module.EXPLORE;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SearchHit> search(UUID ownerId, SearchTerms terms, int limit) {
        return experiences.searchOwn(ownerId, terms.pattern(), PageRequest.of(0, SearchTerms.CANDIDATES)).stream()
                .filter(e -> terms.matches(e.getTitle(), e.getDescription(), e.getTips(), e.getLocation()))
                .limit(limit)
                .map(e -> new SearchHit(SearchKind.EXPERIENCE, e.getId(), null, e.getTitle(),
                        terms.snippet(160, e.getLocation(), e.getDescription(), e.getTips()), e.getUpdatedAt(), terms.matchesTitle(e.getTitle())))
                .toList();
    }
}
