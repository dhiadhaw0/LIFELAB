package com.lifelab.auth.controller;

import com.lifelab.auth.dto.ChangePasswordRequest;
import com.lifelab.auth.dto.EmailRequest;
import com.lifelab.auth.dto.LoginRequest;
import com.lifelab.auth.dto.RegisterRequest;
import com.lifelab.auth.dto.ResetPasswordRequest;
import com.lifelab.auth.dto.TokenRequest;
import com.lifelab.auth.service.PasswordResetService;
import com.lifelab.auth.service.RegistrationService;
import com.lifelab.auth.service.SessionService;
import com.lifelab.common.exception.UnauthenticatedException;
import com.lifelab.security.AuthCookies;
import com.lifelab.security.AuthenticatedUser;
import com.lifelab.user.dto.UserResponse;
import com.lifelab.user.mapper.UserMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication")
public class AuthController {

    private final RegistrationService registration;
    private final SessionService sessions;
    private final PasswordResetService passwordReset;
    private final AuthCookies cookies;
    private final UserMapper userMapper;

    public AuthController(
            RegistrationService registration,
            SessionService sessions,
            PasswordResetService passwordReset,
            AuthCookies cookies,
            UserMapper userMapper) {
        this.registration = registration;
        this.sessions = sessions;
        this.passwordReset = passwordReset;
        this.cookies = cookies;
        this.userMapper = userMapper;
    }

    @Operation(summary = "Obtain the CSRF cookie (XSRF-TOKEN) before the first state-changing request")
    @GetMapping("/csrf")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void csrf() {
        // The cookie is written by CsrfCookieFilter.
    }

    @Operation(summary = "Register. Always answers 202 so it cannot be used to discover registered e-mails")
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void register(@Valid @RequestBody RegisterRequest request) {
        registration.register(request.email(), request.password(), request.displayName());
    }

    @PostMapping("/verify-email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verifyEmail(@Valid @RequestBody TokenRequest request) {
        registration.verifyEmail(request.token());
    }

    @PostMapping("/resend-verification")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void resendVerification(@Valid @RequestBody EmailRequest request) {
        registration.resendVerification(request.email());
    }

    @Operation(summary = "Log in; sets HttpOnly access and refresh cookies")
    @PostMapping("/login")
    public UserResponse login(
            @Valid @RequestBody LoginRequest request, HttpServletRequest http, HttpServletResponse response) {
        SessionService.Session s = sessions.login(
                request.email(), request.password(), http.getHeader(HttpHeaders.USER_AGENT));
        cookies.write(response, s.accessToken(), s.refreshToken());
        return userMapper.toResponse(s.account());
    }

    @Operation(summary = "Rotate the refresh token and issue a new access token")
    @PostMapping("/refresh")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void refresh(HttpServletRequest http, HttpServletResponse response) {
        String raw = AuthCookies.read(http, AuthCookies.REFRESH)
                .orElseThrow(() -> new UnauthenticatedException("Invalid session"));
        try {
            SessionService.Session s = sessions.refresh(raw, http.getHeader(HttpHeaders.USER_AGENT));
            cookies.write(response, s.accessToken(), s.refreshToken());
        } catch (UnauthenticatedException e) {
            cookies.clear(response);
            throw e;
        }
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest http, HttpServletResponse response) {
        sessions.logout(AuthCookies.read(http, AuthCookies.REFRESH).orElse(null));
        cookies.clear(response);
    }

    @Operation(summary = "Change password while signed in; ends all other sessions and keeps this one")
    @PostMapping("/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody ChangePasswordRequest request,
            HttpServletRequest http,
            HttpServletResponse response) {
        SessionService.Session s = sessions.changePassword(
                principal.id(), request.currentPassword(), request.newPassword(), http.getHeader(HttpHeaders.USER_AGENT));
        cookies.write(response, s.accessToken(), s.refreshToken());
    }

    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void forgotPassword(@Valid @RequestBody EmailRequest request) {
        passwordReset.requestReset(request.email());
    }

    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordReset.reset(request.token(), request.newPassword());
    }
}
