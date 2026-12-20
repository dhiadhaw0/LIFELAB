package com.lifelab.write.service;

import com.lifelab.common.journey.MomentText;
import com.lifelab.common.search.SearchHit;
import com.lifelab.common.search.SearchKind;
import com.lifelab.common.search.SearchSource;
import com.lifelab.common.search.SearchTerms;
import com.lifelab.write.model.PostKind;
import com.lifelab.write.repository.PostRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Everything its author has written: articles (drafts too) and private journal entries. */
@Component
class PostSearch implements SearchSource {

    private final PostRepository posts;

    PostSearch(PostRepository posts) {
        this.posts = posts;
    }

    @Override
    public SearchKind.Module module() {
        return SearchKind.Module.WRITE;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SearchHit> search(UUID ownerId, SearchTerms terms, int limit) {
        return posts.searchOwn(ownerId, terms.pattern(), PageRequest.of(0, SearchTerms.CANDIDATES)).stream()
                .filter(p -> terms.matches(p.getTitle(), p.getSubtitle(), p.getContent()))
                .limit(limit)
                .map(p -> new SearchHit(p.getKind() == PostKind.ARTICLE ? SearchKind.ARTICLE : SearchKind.JOURNAL_ENTRY, p.getId(), null,
                        MomentText.orElse(p.getTitle(), p.getKind() == PostKind.ARTICLE ? "Untitled article" : "Untitled entry"),
                        terms.snippet(160, p.getSubtitle(), p.getContent()), p.getUpdatedAt(), terms.matchesTitle(p.getTitle())))
                .toList();
    }
}
