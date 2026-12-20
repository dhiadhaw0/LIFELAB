package com.lifelab.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.lifelab.config.AuthProperties;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

class AuthCookiesTest {

    private static List<String> cookies(boolean secure, boolean clear) {
        AuthProperties props = new AuthProperties("x".repeat(40), Duration.ofMinutes(15), Duration.ofDays(30),
                Duration.ofHours(24), Duration.ofHours(1), secure, "http://localhost:3000");
        AuthCookies c = new AuthCookies(props);
        MockHttpServletResponse response = new MockHttpServletResponse();
        if (clear) {
            c.clear(response);
        } else {
            c.write(response, "ACCESS", "REFRESH");
        }
        return response.getHeaders("Set-Cookie");
    }

    @Test
    void accessCookieIsHttpOnlyLaxSitewideAndShortLived() {
        String access = cookies(true, false).stream().filter(s -> s.startsWith("lifelab_access=")).findFirst().orElseThrow();
        assertThat(access).contains("HttpOnly", "Secure", "SameSite=Lax", "Path=/", "Max-Age=900");
    }

    @Test
    void refreshCookieIsHttpOnlyStrictAndScopedToTheAuthPath() {
        String refresh = cookies(true, false).stream().filter(s -> s.startsWith("lifelab_refresh=")).findFirst().orElseThrow();
        assertThat(refresh).contains("HttpOnly", "Secure", "SameSite=Strict", "Path=/api/v1/auth", "Max-Age=2592000");
    }

    @Test
    void secureFlagCanBeDisabledForLocalHttp() {
        assertThat(cookies(false, false)).noneMatch(s -> s.contains("Secure"));
    }

    @Test
    void clearingExpiresBothCookiesWithMatchingAttributes() {
        assertThat(cookies(true, true)).hasSize(2).allMatch(s -> s.contains("Max-Age=0") && s.contains("HttpOnly"));
    }
}
