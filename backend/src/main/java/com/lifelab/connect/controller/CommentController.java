package com.lifelab.connect.controller;

import com.lifelab.common.connect.ContentType;
import com.lifelab.common.response.PageResponse;
import com.lifelab.connect.dto.CommentRequest;
import com.lifelab.connect.dto.CommentResponse;
import com.lifelab.connect.service.CommentService;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/comments")
@Tag(name = "Connect")
public class CommentController {

    private final CommentService comments;

    public CommentController(CommentService comments) {
        this.comments = comments;
    }

    @Operation(summary = "The comments on a public article or experience, oldest first. Anyone who can read it can read them")
    @GetMapping
    public ResponseEntity<PageResponse<CommentResponse>> list(@RequestParam ContentType targetType, @RequestParam UUID targetId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal AuthenticatedUser viewer) {
        return ProfileController.viewerSpecific(comments.list(viewer == null ? null : viewer.id(), targetType, targetId, page, size));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse create(@Valid @RequestBody CommentRequest request) {
        return comments.create(CurrentUser.id(), request.targetType(), request.targetId(), request.body());
    }

    @Operation(summary = "Remove a comment I wrote, or one on something I published")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        comments.delete(CurrentUser.id(), id);
    }
}
