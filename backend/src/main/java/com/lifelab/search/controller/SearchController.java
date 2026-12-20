package com.lifelab.search.controller;

import com.lifelab.common.response.PageResponse;
import com.lifelab.common.search.SearchKind;
import com.lifelab.search.dto.SearchResult;
import com.lifelab.search.service.SearchService;
import com.lifelab.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/search")
@Tag(name = "Search")
public class SearchController {

    private final SearchService search;

    public SearchController(SearchService search) {
        this.search = search;
    }

    @Operation(summary = "Search my own articles, journal, books, notes, quotes, links, projects, experiences, goals and reflections. "
            + "Every word of q (2 to 100 characters, up to 5 words) must appear. Best matches first")
    @GetMapping
    public PageResponse<SearchResult> search(@RequestParam String q, @RequestParam(required = false) SearchKind.Module module,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return search.search(CurrentUser.id(), q, module, page, size);
    }
}
