package com.lifelab.write.controller;

import com.lifelab.common.response.PageResponse;
import com.lifelab.security.AuthenticatedUser;
import com.lifelab.security.CurrentUser;
import com.lifelab.write.dto.CategoryResponse;
import com.lifelab.write.dto.CreatePostRequest;
import com.lifelab.write.dto.PostFilter;
import com.lifelab.write.dto.PostResponse;
import com.lifelab.write.dto.PostStats;
import com.lifelab.write.dto.PostSummary;
import com.lifelab.write.dto.TagCount;
import com.lifelab.write.dto.UpdatePostRequest;
import com.lifelab.write.model.PostKind;
import com.lifelab.write.model.PostStatus;
import com.lifelab.write.service.CategoryCatalog;
import com.lifelab.write.service.PostService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/posts")
@Tag(name = "Write")
public class PostController {

    private final PostService service;
    private final CategoryCatalog categories;

    public PostController(PostService service, CategoryCatalog categories) {
        this.service = service;
        this.categories = categories;
    }

    @Operation(summary = "List my posts (articles and journal entries), with filtering, search, sorting and paging")
    @GetMapping
    public PageResponse<PostSummary> list(
            @RequestParam(required = false) PostKind kind,
            @RequestParam(required = false) PostStatus status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String tag,
            @RequestParam(name = "q", required = false) String query,
            @Parameter(description = "updated | created | published | title (use published with status=PUBLISHED)")
            @RequestParam(defaultValue = "updated") String sort,
            @RequestParam(defaultValue = "desc") String dir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.list(CurrentUser.id(), new PostFilter(kind, status, category, tag, query), sort,
                "asc".equalsIgnoreCase(dir), page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostResponse create(@Valid @RequestBody CreatePostRequest request) {
        return service.create(CurrentUser.id(), request);
    }

    @Operation(summary = "Read a post. The author sees any of their posts; everyone else only sees PUBLISHED articles")
    @GetMapping("/{id}")
    public ResponseEntity<PostResponse> get(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser viewer) {
        PostResponse body = service.get(viewer == null ? null : viewer.id(), id);
        return ResponseEntity.ok()
                // The answer depends on who is asking; never let a shared cache mix them up.
                .cacheControl(CacheControl.noCache().cachePrivate())
                .header(HttpHeaders.VARY, "Cookie")
                .body(body);
    }

    @PutMapping("/{id}")
    public PostResponse update(@PathVariable UUID id, @Valid @RequestBody UpdatePostRequest request) {
        return service.update(CurrentUser.id(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(CurrentUser.id(), id);
    }

    @Operation(summary = "Make an article public (title and content required; journal entries cannot be published)")
    @PostMapping("/{id}/publish")
    public PostResponse publish(@PathVariable UUID id) {
        return service.publish(CurrentUser.id(), id);
    }

    @Operation(summary = "Take a published article offline (it becomes private)")
    @PostMapping("/{id}/unpublish")
    public PostResponse unpublish(@PathVariable UUID id) {
        return service.unpublish(CurrentUser.id(), id);
    }

    @GetMapping("/stats")
    public PostStats stats() {
        return service.stats(CurrentUser.id());
    }

    @Operation(summary = "My tags with usage counts")
    @GetMapping("/tags")
    public List<TagCount> tags() {
        return service.tagsOf(CurrentUser.id());
    }

    @GetMapping("/categories")
    public List<CategoryResponse> categories() {
        return categories.all();
    }
}
