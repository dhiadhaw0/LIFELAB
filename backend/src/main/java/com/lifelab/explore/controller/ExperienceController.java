package com.lifelab.explore.controller;

import com.lifelab.common.response.PageResponse;
import com.lifelab.explore.dto.CategoryCount;
import com.lifelab.explore.dto.ExperienceFilter;
import com.lifelab.explore.dto.ExperienceRequest;
import com.lifelab.explore.dto.ExperienceResponse;
import com.lifelab.explore.dto.ExperienceStats;
import com.lifelab.explore.dto.ExperienceSummary;
import com.lifelab.explore.dto.GalleryItem;
import com.lifelab.explore.dto.ImageCreateRequest;
import com.lifelab.explore.dto.ImageResponse;
import com.lifelab.explore.dto.ImageUpdateRequest;
import com.lifelab.explore.dto.StatusRequest;
import com.lifelab.explore.model.ExperienceKind;
import com.lifelab.explore.model.ExperienceStatus;
import com.lifelab.explore.model.Visibility;
import com.lifelab.explore.service.ExperienceImageService;
import com.lifelab.explore.service.ExperienceService;
import com.lifelab.security.AuthenticatedUser;
import com.lifelab.security.CurrentUser;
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

/** Places, activities and trips. Private to their owner unless marked PUBLIC. */
@RestController
@RequestMapping("/api/v1/experiences")
@Tag(name = "Explore")
public class ExperienceController {

    private final ExperienceService experiences;
    private final ExperienceImageService images;

    public ExperienceController(ExperienceService experiences, ExperienceImageService images) {
        this.experiences = experiences;
        this.images = images;
    }

    @Operation(summary = "List my experiences with filtering, search, sorting and paging")
    @GetMapping
    public PageResponse<ExperienceSummary> list(
            @RequestParam(required = false) ExperienceStatus status,
            @RequestParam(required = false) ExperienceKind kind,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Boolean favorite,
            @RequestParam(required = false) Visibility visibility,
            @RequestParam(name = "q", required = false) String query,
            @Parameter(description = "updated | created | title | date | rating") @RequestParam(defaultValue = "updated") String sort,
            @RequestParam(defaultValue = "desc") String dir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return experiences.list(CurrentUser.id(), new ExperienceFilter(status, kind, category, favorite, visibility, query), sort,
                "asc".equalsIgnoreCase(dir), page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExperienceResponse create(@Valid @RequestBody ExperienceRequest request) {
        return experiences.create(CurrentUser.id(), request);
    }

    @Operation(summary = "Read an experience. Anyone may read a PUBLIC one; anything else is a 404 unless it is yours")
    @GetMapping("/{id}")
    public ResponseEntity<ExperienceResponse> get(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser viewer) {
        ExperienceResponse body = experiences.get(viewer == null ? null : viewer.id(), id);
        return ResponseEntity.ok()
                // The answer depends on who is asking; never let a shared cache mix them up.
                .cacheControl(CacheControl.noCache().cachePrivate())
                .header(HttpHeaders.VARY, "Cookie")
                .body(body);
    }

    @Operation(summary = "Replace an experience's details. `version` is required (409 when stale)")
    @PutMapping("/{id}")
    public ExperienceResponse update(@PathVariable UUID id, @Valid @RequestBody ExperienceRequest request) {
        return experiences.update(CurrentUser.id(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        experiences.delete(CurrentUser.id(), id);
    }

    @Operation(summary = "Change the status only (a rating is dropped when leaving DONE; DONE needs a date that is not in the future)")
    @PutMapping("/{id}/status")
    public ExperienceResponse status(@PathVariable UUID id, @Valid @RequestBody StatusRequest request) {
        return experiences.setStatus(CurrentUser.id(), id, request.status());
    }

    @Operation(summary = "Make an experience public or private; its photos follow")
    @PutMapping("/{id}/visibility")
    public ExperienceResponse visibility(@PathVariable UUID id, @Valid @RequestBody VisibilityBody request) {
        return experiences.setVisibility(CurrentUser.id(), id, request.visibility());
    }

    @Operation(summary = "Mark or unmark as a favourite")
    @PutMapping("/{id}/favorite")
    public ExperienceResponse favorite(@PathVariable UUID id, @Valid @RequestBody FavoriteBody request) {
        return experiences.setFavorite(CurrentUser.id(), id, request.favorite());
    }

    @Operation(summary = "Dashboard: counts per status, favourites, upcoming and recent experiences, visits per month, photos")
    @GetMapping("/stats")
    public ExperienceStats stats() {
        return experiences.stats(CurrentUser.id());
    }

    @Operation(summary = "My experience categories with how many experiences each has")
    @GetMapping("/categories")
    public List<CategoryCount> categories() {
        return experiences.categories(CurrentUser.id());
    }

    @Operation(summary = "The photo gallery across experiences, newest first")
    @GetMapping("/gallery")
    public PageResponse<GalleryItem> gallery(
            @RequestParam(required = false) UUID experienceId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "24") int size) {
        return images.gallery(CurrentUser.id(), experienceId, page, size);
    }

    // ---- photos ----

    @Operation(summary = "Add an uploaded photo (purpose EXPERIENCE_IMAGE)")
    @PostMapping("/{id}/images")
    @ResponseStatus(HttpStatus.CREATED)
    public ImageResponse addImage(@PathVariable UUID id, @Valid @RequestBody ImageCreateRequest request) {
        return images.create(CurrentUser.id(), id, request);
    }

    @PutMapping("/{id}/images/{imageId}")
    public ImageResponse updateImage(@PathVariable UUID id, @PathVariable UUID imageId, @Valid @RequestBody ImageUpdateRequest request) {
        return images.update(CurrentUser.id(), id, imageId, request);
    }

    @DeleteMapping("/{id}/images/{imageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteImage(@PathVariable UUID id, @PathVariable UUID imageId) {
        images.delete(CurrentUser.id(), id, imageId);
    }

    public record VisibilityBody(@jakarta.validation.constraints.NotNull Visibility visibility) {
    }

    public record FavoriteBody(@jakarta.validation.constraints.NotNull Boolean favorite) {
    }
}
