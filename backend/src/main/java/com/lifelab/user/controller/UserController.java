package com.lifelab.user.controller;

import com.lifelab.common.exception.UnauthenticatedException;
import com.lifelab.security.AuthenticatedUser;
import com.lifelab.user.dto.UserResponse;
import com.lifelab.user.mapper.UserMapper;
import com.lifelab.user.service.UserService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users")
public class UserController {

    private final UserService userService;
    private final UserMapper mapper;

    public UserController(UserService userService, UserMapper mapper) {
        this.userService = userService;
        this.mapper = mapper;
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal AuthenticatedUser principal) {
        return userService.findById(principal.id())
                .filter(a -> a.enabled())
                .map(mapper::toResponse)
                // A valid token for an account that was deleted or disabled is no longer a session.
                .orElseThrow(() -> new UnauthenticatedException("Session is no longer valid"));
    }
}
