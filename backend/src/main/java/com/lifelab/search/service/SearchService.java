package com.lifelab.search.service;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.common.response.PageResponse;
import com.lifelab.common.search.SearchHit;
import com.lifelab.common.search.SearchKind;
import com.lifelab.common.search.SearchSource;
import com.lifelab.common.search.SearchTerms;
import com.lifelab.search.dto.SearchResult;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Searches everything a person owns, across every module ({@link SearchSource}). Nothing is indexed or copied: each module
 * answers from its own tables, so a result can never be stale, and only the caller's own items are ever looked at.
 * Items with every word in the title come first, then the most recently changed.
 */
@Service
public class SearchService {

    static final int MAX_PAGE_SIZE = 50;
    /** Each kind of thing contributes at most this many hits, so one prolific module cannot drown the others. */
    static final int PER_SOURCE_LIMIT = 50;

    private static final Comparator<SearchResult> BEST_FIRST = Comparator.comparing(SearchResult::titleMatch).reversed()
            .thenComparing(SearchResult::updatedAt, Comparator.reverseOrder())
            .thenComparing(SearchResult::id, Comparator.reverseOrder());

    private final List<SearchSource> sources;

    public SearchService(List<SearchSource> sources) {
        this.sources = sources;
    }

    public PageResponse<SearchResult> search(UUID ownerId, String query, SearchKind.Module module, int page, int size) {
        SearchTerms terms = SearchTerms.parse(query);
        if (terms == null) {
            throw new BadRequestException(ErrorCode.BAD_REQUEST,
                    "Search for at least " + SearchTerms.MIN_LENGTH + " and at most " + SearchTerms.MAX_LENGTH + " characters");
        }
        int pageSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        int pageNo = Math.max(page, 0);

        List<SearchResult> all = sources.stream()
                .filter(s -> module == null || s.module() == module)
                .flatMap(s -> s.search(ownerId, terms, PER_SOURCE_LIMIT).stream())
                .map(SearchService::result)
                .sorted(BEST_FIRST)
                .toList();

        int from = (int) Math.min((long) pageNo * pageSize, all.size());
        List<SearchResult> items = all.subList(from, Math.min(from + pageSize, all.size()));
        int totalPages = (all.size() + pageSize - 1) / pageSize;
        return new PageResponse<>(items, pageNo, pageSize, all.size(), totalPages, pageNo + 1 >= totalPages);
    }

    private static SearchResult result(SearchHit h) {
        return new SearchResult(h.kind().module(), h.kind(), h.id(), h.parentId(), h.title(), h.snippet(), h.at(), h.titleMatch());
    }
}
