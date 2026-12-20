package com.lifelab.security;

import static com.lifelab.support.AuthTestSupport.uniqueEmail;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lifelab.support.AbstractIntegrationTest;
import com.lifelab.support.AuthTestSupport;
import com.lifelab.support.AuthTestSupport.Session;
import com.lifelab.support.CapturingEmailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;

/** What every API answer says to the browser and to caches. */
class SecurityHeadersTest extends AbstractIntegrationTest {

    @Autowired
    CapturingEmailService emails;

    @Test
    void privateAnswersAreNeverCachedAndNothingCanBeSniffedOrFramed() throws Exception {
        AuthTestSupport api = new AuthTestSupport(mockMvc);
        Session ada = api.signUp(emails, uniqueEmail(), "Ada Lovelace");

        for (String path : new String[] {"/api/v1/users/me", "/api/v1/ideas", "/api/v1/stats", "/api/v1/assistant/status"}) {
            MockHttpServletResponse r = api.get(path, ada.access()).andExpect(status().isOk()).andReturn().getResponse();
            assertThat(r.getHeader("X-Content-Type-Options")).as(path).isEqualTo("nosniff");
            assertThat(r.getHeader("X-Frame-Options")).as(path).isEqualTo("DENY");
            assertThat(r.getHeader("Cache-Control")).as(path).contains("no-store");
            assertThat(r.getContentType()).as(path).startsWith("application/json");
        }
        // an error is the same RFC 9457 JSON, never an HTML page or a stack trace
        MockHttpServletResponse denied = api.get("/api/v1/ideas").andExpect(status().isUnauthorized()).andReturn().getResponse();
        assertThat(denied.getContentType()).startsWith("application/problem+json");
        assertThat(denied.getContentAsString()).doesNotContain("Exception").doesNotContain(".java").doesNotContain("at com.");
    }

    @Test
    void anUnknownRouteAndABrokenBodyLeakNothing() throws Exception {
        AuthTestSupport api = new AuthTestSupport(mockMvc);
        Session ada = api.signUp(emails, uniqueEmail(), "Ada Lovelace");
        String missing = api.get("/api/v1/definitely-not-here", ada.access()).andReturn().getResponse().getContentAsString();
        assertThat(missing).doesNotContain("Exception").doesNotContain("org.springframework");
        String broken = api.json(org.springframework.http.HttpMethod.POST, "/api/v1/ideas", "{not json", ada.access()).andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();
        assertThat(broken).doesNotContain("Exception").doesNotContain("com.fasterxml").doesNotContain("org.springframework");
    }
}
