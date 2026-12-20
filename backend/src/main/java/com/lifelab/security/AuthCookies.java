package com.lifelab.security;

import com.lifelab.config.AuthProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * Single place that knows the auth cookie contract.
 * <ul>
 *   <li>access token: HttpOnly, SameSite=Lax, path /, lifetime = access TTL</li>
 *   <li>refresh token: HttpOnly, SameSite=Strict, path /api/v1/auth only (never sent to other endpoints)</li>
 * </ul>
 * Both are {@code Secure} unless explicitly disabled for plain-HTTP local development.
 */
@Component
public class AuthCookies {

    public static final String ACCESS = "lifelab_access";
    public static final String REFRESH = "lifelab_refresh";
    static final String REFRESH_PATH = "/api/v1/auth";

    private final AuthProperties props;

    public AuthCookies(AuthProperties props) {
        this.props = props;
    }

    public void write(HttpServletResponse response, String accessToken, String refreshToken) {
        add(response, build(ACCESS, accessToken, "/", "Lax", props.accessTokenTtl()));
        add(response, build(REFRESH, refreshToken, REFRESH_PATH, "Strict", props.refreshTokenTtl()));
    }

    public void clear(HttpServletResponse response) {
        add(response, build(ACCESS, "", "/", "Lax", Duration.ZERO));
        add(response, build(REFRESH, "", REFRESH_PATH, "Strict", Duration.ZERO));
    }

    public static Optional<String> read(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }
        return Arrays.stream(cookies)
                .filter(c -> name.equals(c.getName()))
                .map(Cookie::getValue)
                .filter(v -> !v.isBlank())
                .findFirst();
    }

    private ResponseCookie build(String name, String value, String path, String sameSite, Duration maxAge) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(props.cookieSecure())
                .sameSite(sameSite)
                .path(path)
                .maxAge(maxAge)
                .build();
    }

    private void add(HttpServletResponse response, ResponseCookie cookie) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
