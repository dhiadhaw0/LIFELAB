package com.lifelab.connect.controller;

import com.lifelab.common.connect.ContentType;
import com.lifelab.connect.dto.Engagement;
import com.lifelab.connect.dto.TargetRequest;
import com.lifelab.connect.service.EngagementService;
import com.lifelab.security.AuthenticatedUser;
import com.lifelab.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/likes")
@Tag(name = "Connect")
public class LikeController {

    private final EngagementService engagement;

    public LikeController(EngagementService engagement) {
        this.engagement = engagement;
    }

    @Operation(summary = "Likes, comments and the caller's own flags for a public article or experience. Anyone may read it")
    @GetMapping
    public ResponseEntity<Engagement> counts(@RequestParam ContentType targetType, @RequestParam UUID targetId,
            @AuthenticationPrincipal AuthenticatedUser viewer) {
        return ProfileController.viewerSpecific(engagement.engagementFor(viewer == null ? null : viewer.id(), targetType, targetId));
    }

    @Operation(summary = "Like a public article or experience. Liking twice is the same as once. Returns the new counts")
    @PostMapping
    public Engagement like(@Valid @RequestBody TargetRequest request) {
        return engagement.like(CurrentUser.id(), request.targetType(), request.targetId());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlike(@RequestParam ContentType targetType, @RequestParam UUID targetId) {
        engagement.unlike(CurrentUser.id(), targetType, targetId);
    }
}
