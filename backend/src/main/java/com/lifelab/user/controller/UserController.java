package com.lifelab.user.controller;

import com.lifelab.common.exception.UnauthenticatedException;
import com.lifelab.security.AuthCookies;
import com.lifelab.security.AuthenticatedUser;
import com.lifelab.user.dto.DeleteAccountRequest;
import com.lifelab.user.dto.ProfileVisibilityRequest;
import com.lifelab.user.dto.UpdateProfileRequest;
import com.lifelab.user.dto.UserAccount;
import com.lifelab.user.dto.UserResponse;
import com.lifelab.user.mapper.UserMapper;
import com.lifelab.user.service.AccountService;
import com.lifelab.user.service.ProfileService;
import com.lifelab.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users")
public class UserController {

    private final UserService userService;
    private final ProfileService profileService;
    private final AccountService accountService;
    private final AuthCookies cookies;
    private final UserMapper mapper;

    public UserController(
            UserService userService,
            ProfileService profileService,
            AccountService accountService,
            AuthCookies cookies,
            UserMapper mapper) {
        this.userService = userService;
        this.profileService = profileService;
        this.accountService = accountService;
        this.cookies = cookies;
        this.mapper = mapper;
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal AuthenticatedUser principal) {
        return mapper.toResponse(activeAccount(principal));
    }

    @PutMapping("/me")
    public UserResponse updateProfile(
            @AuthenticationPrincipal AuthenticatedUser principal, @Valid @RequestBody UpdateProfileRequest request) {
        activeAccount(principal);
        return mapper.toResponse(profileService.update(principal.id(), request.displayName(), request.bio()));
    }

    @Operation(summary = "Make my profile public (people can find and follow me) or private again. Private by default")
    @PutMapping("/me/visibility")
    public UserResponse setVisibility(
            @AuthenticationPrincipal AuthenticatedUser principal, @Valid @RequestBody ProfileVisibilityRequest request) {
        activeAccount(principal);
        return mapper.toResponse(userService.setPublicProfile(principal.id(), request.publicProfile()));
    }

    @PutMapping(path = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserResponse replaceAvatar(
            @AuthenticationPrincipal AuthenticatedUser principal, @RequestParam("file") MultipartFile file) {
        activeAccount(principal);
        return mapper.toResponse(profileService.replaceAvatar(principal.id(), file));
    }

    @DeleteMapping("/me/avatar")
    public UserResponse removeAvatar(@AuthenticationPrincipal AuthenticatedUser principal) {
        activeAccount(principal);
        return mapper.toResponse(profileService.removeAvatar(principal.id()));
    }

    /** Irreversible. Requires the current password; also ends the session on this device. */
    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAccount(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody DeleteAccountRequest request,
            HttpServletResponse response) {
        activeAccount(principal);
        accountService.deleteAccount(principal.id(), request.password());
        cookies.clear(response);
    }

    /** A valid token for an account that was deleted or disabled is no longer a session. */
    private UserAccount activeAccount(AuthenticatedUser principal) {
        return userService.findById(principal.id())
                .filter(UserAccount::enabled)
                .orElseThrow(() -> new UnauthenticatedException("Session is no longer valid"));
    }
}
