package com.lifelab.create.service;

import com.lifelab.common.search.SearchHit;
import com.lifelab.common.search.SearchKind;
import com.lifelab.common.search.SearchSource;
import com.lifelab.common.search.SearchTerms;
import com.lifelab.create.repository.ProjectRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class ProjectSearch implements SearchSource {

    private final ProjectRepository projects;

    ProjectSearch(ProjectRepository projects) {
        this.projects = projects;
    }

    @Override
    public SearchKind.Module module() {
        return SearchKind.Module.CREATE;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SearchHit> search(UUID ownerId, SearchTerms terms, int limit) {
        return projects.searchOwn(ownerId, terms.pattern(), PageRequest.of(0, SearchTerms.CANDIDATES)).stream()
                .filter(p -> terms.matches(p.getTitle(), p.getDescription(), p.getNotes(), p.getFinalResult()))
                .limit(limit)
                .map(p -> new SearchHit(SearchKind.PROJECT, p.getId(), null, p.getTitle(),
                        terms.snippet(160, p.getDescription(), p.getNotes(), p.getFinalResult()), p.getUpdatedAt(), terms.matchesTitle(p.getTitle())))
                .toList();
    }
}
