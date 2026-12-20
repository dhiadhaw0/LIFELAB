package com.lifelab.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lifelab.support.AbstractIntegrationTest;
import com.lifelab.support.AuthTestSupport;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {
        "lifelab.rate-limit.enabled=true",
        "lifelab.rate-limit.rules[0].path=/api/v1/auth/login",
        "lifelab.rate-limit.rules[0].limit=3",
        "lifelab.rate-limit.rules[0].window=10m"
})
class RateLimitTest extends AbstractIntegrationTest {

    @Test
    void loginIsThrottledPerClientAfterTheLimit() throws Exception {
        AuthTestSupport api = new AuthTestSupport(mockMvc);
        Map<String, String> bad = Map.of("email", "nobody@example.com", "password", "wrong-password-1");

        for (int i = 0; i < 3; i++) {
            api.post("/api/v1/auth/login", bad).andExpect(status().isUnauthorized());
        }
        var blocked = api.post("/api/v1/auth/login", bad)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"))
                .andExpect(header().exists("Retry-After"))
                .andReturn();
        assertThat(Long.parseLong(blocked.getResponse().getHeader("Retry-After"))).isPositive();

        // other endpoints are unaffected
        api.post("/api/v1/auth/logout", null).andExpect(status().isNoContent());
    }
}
