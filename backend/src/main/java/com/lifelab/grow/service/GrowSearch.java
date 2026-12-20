package com.lifelab.grow.service;

import com.lifelab.common.journey.MomentText;
import com.lifelab.common.search.SearchHit;
import com.lifelab.common.search.SearchKind;
import com.lifelab.common.search.SearchSource;
import com.lifelab.common.search.SearchTerms;
import com.lifelab.grow.repository.GoalRepository;
import com.lifelab.grow.repository.JournalRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Goals and the Grow journal. Private by nature: only ever searched by their owner. */
@Component
class GrowSearch implements SearchSource {

    private final GoalRepository goals;
    private final JournalRepository journal;

    GrowSearch(GoalRepository goals, JournalRepository journal) {
        this.goals = goals;
        this.journal = journal;
    }

    @Override
    public SearchKind.Module module() {
        return SearchKind.Module.GROW;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SearchHit> search(UUID ownerId, SearchTerms terms, int limit) {
        var candidates = PageRequest.of(0, SearchTerms.CANDIDATES);
        List<SearchHit> hits = new ArrayList<>();
        goals.searchOwn(ownerId, terms.pattern(), candidates).stream()
                .filter(g -> terms.matches(g.getTitle(), g.getDescription()))
                .limit(limit)
                .forEach(g -> hits.add(new SearchHit(SearchKind.GOAL, g.getId(), null, g.getTitle(), terms.snippet(160, g.getDescription()),
                        g.getUpdatedAt(), terms.matchesTitle(g.getTitle()))));
        journal.searchOwn(ownerId, terms.pattern(), candidates).stream()
                .filter(j -> terms.matches(j.getTitle(), j.getContent()))
                .limit(limit)
                .forEach(j -> hits.add(new SearchHit(SearchKind.GROW_ENTRY, j.getId(), null,
                        MomentText.orElse(j.getTitle(), MomentText.snippet(j.getContent(), 60)), terms.snippet(160, j.getContent()), j.getUpdatedAt(),
                        terms.matchesTitle(j.getTitle()))));
        return hits;
    }
}
