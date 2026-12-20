package com.lifelab.inspire.service;

import com.lifelab.common.search.SearchHit;
import com.lifelab.common.search.SearchKind;
import com.lifelab.common.search.SearchSource;
import com.lifelab.common.search.SearchTerms;
import com.lifelab.inspire.repository.ChallengeRepository;
import com.lifelab.inspire.repository.IdeaRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class InspireSearch implements SearchSource {

    private final IdeaRepository ideas;
    private final ChallengeRepository challenges;

    InspireSearch(IdeaRepository ideas, ChallengeRepository challenges) {
        this.ideas = ideas;
        this.challenges = challenges;
    }

    @Override
    public SearchKind.Module module() {
        return SearchKind.Module.INSPIRE;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SearchHit> search(UUID ownerId, SearchTerms terms, int limit) {
        var candidates = PageRequest.of(0, SearchTerms.CANDIDATES);
        List<SearchHit> hits = new ArrayList<>();
        ideas.searchOwn(ownerId, terms.pattern(), candidates).stream()
                .filter(i -> terms.matches(i.getTitle(), i.getNote()))
                .limit(limit)
                .forEach(i -> hits.add(new SearchHit(SearchKind.IDEA, i.getId(), null, i.getTitle(), terms.snippet(160, i.getNote()), i.getUpdatedAt(),
                        terms.matchesTitle(i.getTitle()))));
        challenges.searchOwn(ownerId, terms.pattern(), candidates).stream()
                .filter(c -> terms.matches(c.getTitle(), c.getDescription()))
                .limit(limit)
                .forEach(c -> hits.add(new SearchHit(SearchKind.CHALLENGE, c.getId(), null, c.getTitle(), terms.snippet(160, c.getDescription()),
                        c.getUpdatedAt(), terms.matchesTitle(c.getTitle()))));
        return hits;
    }
}
