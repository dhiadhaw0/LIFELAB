package com.lifelab.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.lifelab.support.AbstractIntegrationTest;
import com.lifelab.support.AuthTestSupport;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Walks every endpoint the application really exposes and calls it with no session. Anything not on the explicit public
 * list must answer 401, so a new endpoint is private unless somebody decides, here and in {@code SecurityConfig}, that it
 * is not. This is a guard against forgetting a rule, not a substitute for the per-module ownership tests.
 */
class EndpointAccessTest extends AbstractIntegrationTest {

    /**
     * Everything that may be called without signing in (controller patterns; SecurityConfig narrows the id to a UUID so
     * that /posts/stats and the like stay private). Each entry has a reason in SecurityConfig.
     */
    private static final Set<String> PUBLIC = Set.of(
            "GET /api/v1/files/{id}",
            "GET /api/v1/posts/{id}",
            "GET /api/v1/experiences/{id}",
            "GET /api/v1/profiles/{id}",
            "GET /api/v1/profiles/{id}/content",
            "GET /api/v1/comments",
            "GET /api/v1/likes");

    private static final String AUTH_PREFIX = "/api/v1/auth/";
    private static final String UNAUTHENTICATED_BY_NATURE_EXCEPT = "/api/v1/auth/change-password";

    @Autowired
    @org.springframework.beans.factory.annotation.Qualifier("requestMappingHandlerMapping")
    RequestMappingHandlerMapping mappings;

    record Endpoint(String method, String pattern) {
        String label() {
            return method + " " + pattern;
        }

        /** The pattern with every path variable (including a regex with braces inside it) replaced by a UUID. */
        String sample() {
            StringBuilder out = new StringBuilder();
            int depth = 0;
            for (char c : pattern.toCharArray()) {
                if (c == '{') {
                    if (depth++ == 0) {
                        out.append("00000000-0000-0000-0000-000000000000");
                    }
                } else if (c == '}') {
                    depth--;
                } else if (depth == 0) {
                    out.append(c);
                }
            }
            return out.toString();
        }
    }

    List<Endpoint> endpoints() {
        List<Endpoint> all = new ArrayList<>();
        for (Map.Entry<RequestMappingInfo, HandlerMethod> e : mappings.getHandlerMethods().entrySet()) {
            var patterns = e.getKey().getPathPatternsCondition();
            if (patterns == null) {
                continue;
            }
            for (String pattern : patterns.getPatternValues()) {
                if (!pattern.startsWith("/api/")) {
                    continue; // actuator and documentation are covered by their own rules and by being off in production
                }
                var methods = e.getKey().getMethodsCondition().getMethods();
                if (methods.isEmpty()) {
                    all.add(new Endpoint("GET", pattern));
                }
                methods.forEach(m -> all.add(new Endpoint(m.name(), pattern)));
            }
        }
        return all;
    }

    private boolean isPublic(Endpoint e) {
        if (PUBLIC.contains(e.label())) {
            return true;
        }
        return e.pattern().startsWith(AUTH_PREFIX) && !e.pattern().equals(UNAUTHENTICATED_BY_NATURE_EXCEPT);
    }

    @Test
    void theWalkReallyFindsTheApplication() {
        // so a refactor of how mappings are read cannot make the test below pass by checking nothing
        List<Endpoint> all = endpoints();
        assertThat(all.size()).isGreaterThan(100);
        assertThat(all.stream().map(Endpoint::label)).contains("GET /api/v1/ideas", "POST /api/v1/assistant/suggestions", "GET /api/v1/stats");
        assertThat(all.stream().filter(this::isPublic).map(Endpoint::label)).containsAll(PUBLIC);
    }

    @Test
    void everyEndpointExceptTheExplicitlyPublicOnesRefusesAnonymousCallers() throws Exception {
        AuthTestSupport api = new AuthTestSupport(mockMvc);
        Set<String> notRefused = new TreeSet<>();
        int checked = 0;
        for (Endpoint e : endpoints()) {
            if (isPublic(e)) {
                continue;
            }
            int status = e.method().equals("GET")
                    ? api.get(e.sample()).andReturn().getResponse().getStatus()
                    : api.json(HttpMethod.valueOf(e.method()), e.sample(), Map.of(), new jakarta.servlet.http.Cookie[0]).andReturn().getResponse().getStatus();
            checked++;
            if (status != 401) {
                notRefused.add(e.label() + " -> " + status);
            }
        }
        assertThat(checked).isGreaterThan(80);
        assertThat(notRefused).as("endpoints reachable without a session that are not on the public list").isEmpty();
    }
}
