package com.lifelab.connect.controller;

import com.lifelab.connect.dto.FollowRequest;
import com.lifelab.connect.service.FollowService;
import com.lifelab.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/follows")
@Tag(name = "Connect")
public class FollowController {

    private final FollowService follows;

    public FollowController(FollowService follows) {
        this.follows = follows;
    }

    @Operation(summary = "Follow someone with a public profile. Following twice is the same as once")
    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void follow(@Valid @RequestBody FollowRequest request) {
        follows.follow(CurrentUser.id(), request.userId());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unfollow(@RequestParam UUID userId) {
        follows.unfollow(CurrentUser.id(), userId);
    }
}
