package com.lifelab.auth;

import static com.lifelab.support.AuthTestSupport.uniqueEmail;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lifelab.support.AbstractIntegrationTest;
import com.lifelab.support.AuthTestSupport;
import com.lifelab.support.AuthTestSupport.Session;
import com.lifelab.support.CapturingEmailService;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.TestPropertySource;

/** Writes that no specific rule names (sub-resources, autosave...) still have a ceiling; reads and named rules are separate. */
@TestPropertySource(properties = {
        "lifelab.rate-limit.enabled=true",
        "lifelab.rate-limit.default-writes.limit=4",
        "lifelab.rate-limit.default-writes.window=10m",
        "lifelab.rate-limit.rules[0].path=/api/v1/auth/login",
        "lifelab.rate-limit.rules[0].limit=1000",
        "lifelab.rate-limit.rules[0].window=10m"
})
class RateLimitDefaultWritesTest extends AbstractIntegrationTest {

    @Autowired
    CapturingEmailService emails;

    @Test
    void aWriteWithoutItsOwnRuleStopsAtTheGeneralCeilingButReadsDoNot() throws Exception {
        AuthTestSupport api = new AuthTestSupport(mockMvc);
        // signing up uses named or auth paths; the ceiling is spent only by writes with no rule of their own
        Session ada = api.signUp(emails, uniqueEmail(), "Ada Lovelace");
        String id = api.post("/api/v1/ideas", Map.of("title", "An idea"), ada.access()).andReturn().getResponse().getContentAsString();
        String ideaId = new com.fasterxml.jackson.databind.ObjectMapper().readTree(id).get("id").asText();

        int refused = 0;
        for (int i = 0; i < 8; i++) {
            var r = api.json(HttpMethod.PUT, "/api/v1/ideas/" + ideaId + "/pin", Map.of("pinned", i % 2 == 0), ada.access()).andReturn().getResponse();
            if (r.getStatus() == 429) {
                refused++;
                org.assertj.core.api.Assertions.assertThat(r.getHeader("Retry-After")).isNotBlank();
            }
        }
        org.assertj.core.api.Assertions.assertThat(refused).as("pin calls over the ceiling").isGreaterThanOrEqualTo(3);

        // reading is never limited by it
        for (int i = 0; i < 10; i++) {
            api.get("/api/v1/ideas/" + ideaId, ada.access()).andExpect(status().isOk());
        }
        // a rule of its own is judged by its own budget
        api.post("/api/v1/auth/login", Map.of("email", "nobody@example.com", "password", "wrong-password-1")).andExpect(status().isUnauthorized());
    }
}
