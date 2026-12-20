package com.lifelab.connect.controller;

import com.lifelab.common.response.PageResponse;
import com.lifelab.connect.dto.ContentCard;
import com.lifelab.connect.dto.PersonResponse;
import com.lifelab.connect.dto.ProfileResponse;
import com.lifelab.connect.service.CommunityService;
import com.lifelab.connect.service.FollowService;
import com.lifelab.security.AuthenticatedUser;
import com.lifelab.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** People who made their profile public. A profile that is not public is a 404, like one that does not exist. */
@RestController
@RequestMapping("/api/v1/profiles")
@Tag(name = "Connect")
public class ProfileController {

    private final CommunityService community;
    private final FollowService follows;

    public ProfileController(CommunityService community, FollowService follows) {
        this.community = community;
        this.follows = follows;
    }

    @Operation(summary = "Find people by name (a blank query lists everyone who is public), alphabetically")
    @GetMapping
    public PageResponse<PersonResponse> people(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return community.people(CurrentUser.id(), q, page, size);
    }

    @Operation(summary = "A public profile. Anyone may read it; whether the caller follows it is only known when signed in")
    @GetMapping("/{id}")
    public ResponseEntity<ProfileResponse> profile(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser viewer) {
        return viewerSpecific(community.profile(viewer == null ? null : viewer.id(), id));
    }

    @Operation(summary = "What a person has made public, newest first")
    @GetMapping("/{id}/content")
    public ResponseEntity<PageResponse<ContentCard>> content(@PathVariable UUID id, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, @AuthenticationPrincipal AuthenticatedUser viewer) {
        return viewerSpecific(community.content(viewer == null ? null : viewer.id(), id, page, size));
    }

    @GetMapping("/{id}/followers")
    public PageResponse<PersonResponse> followers(@PathVariable UUID id, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return follows.followers(CurrentUser.id(), id, page, size);
    }

    @GetMapping("/{id}/following")
    public PageResponse<PersonResponse> following(@PathVariable UUID id, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return follows.following(CurrentUser.id(), id, page, size);
    }

    /** The answer depends on who is asking; never let a shared cache mix them up. */
    static <T> ResponseEntity<T> viewerSpecific(T body) {
        return ResponseEntity.ok().cacheControl(CacheControl.noCache().cachePrivate()).header(HttpHeaders.VARY, "Cookie").body(body);
    }
}
