package com.lifelab.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** Drives the real cookie + CSRF protocol the browser uses, via MockMvc. */
public class AuthTestSupport {

    public static final String PASSWORD = "correct-horse-9";

    private final MockMvc mvc;
    private final ObjectMapper json = new ObjectMapper();

    public AuthTestSupport(MockMvc mvc) {
        this.mvc = mvc;
    }

    public static String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }

    /** A fresh CSRF token, as obtained by the SPA from GET /auth/csrf. */
    public String csrfToken() throws Exception {
        MvcResult r = mvc.perform(MockMvcRequestBuilders.get("/api/v1/auth/csrf")).andReturn();
        Cookie c = r.getResponse().getCookie("XSRF-TOKEN");
        if (c == null) {
            throw new AssertionError("Server did not issue an XSRF-TOKEN cookie");
        }
        return c.getValue();
    }

    /** POST JSON with a valid CSRF cookie/header pair plus any extra cookies. */
    public ResultActions post(String path, Object body, Cookie... cookies) throws Exception {
        String csrf = csrfToken();
        MockHttpServletRequestBuilder req = MockMvcRequestBuilders.post(path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body == null ? Map.of() : body))
                .cookie(new Cookie("XSRF-TOKEN", csrf))
                .header("X-XSRF-TOKEN", csrf);
        if (cookies.length > 0) {
            req.cookie(cookies);
        }
        return mvc.perform(req);
    }

    public ResultActions get(String path, Cookie... cookies) throws Exception {
        MockHttpServletRequestBuilder req = MockMvcRequestBuilders.get(path);
        if (cookies.length > 0) {
            req.cookie(cookies);
        }
        return mvc.perform(req);
    }

    /** Any JSON request with a valid CSRF pair (PUT, DELETE...). */
    public ResultActions json(org.springframework.http.HttpMethod method, String path, Object body, Cookie... cookies)
            throws Exception {
        String csrf = csrfToken();
        MockHttpServletRequestBuilder req = MockMvcRequestBuilders.request(method, path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body == null ? Map.of() : body))
                .cookie(new Cookie("XSRF-TOKEN", csrf))
                .header("X-XSRF-TOKEN", csrf);
        if (cookies.length > 0) {
            req.cookie(cookies);
        }
        return mvc.perform(req);
    }

    /** Multipart upload with a valid CSRF pair. */
    public ResultActions upload(org.springframework.http.HttpMethod method, String path,
            org.springframework.mock.web.MockMultipartFile file, Map<String, String> params, Cookie... cookies)
            throws Exception {
        String csrf = csrfToken();
        var req = MockMvcRequestBuilders.multipart(method, path).file(file)
                .cookie(new Cookie("XSRF-TOKEN", csrf))
                .header("X-XSRF-TOKEN", csrf);
        params.forEach(req::param);
        if (cookies.length > 0) {
            req.cookie(cookies);
        }
        return mvc.perform(req);
    }

    /** Registers, confirms the e-mail through the captured message, logs in, and returns the session cookies. */
    public Session signUp(CapturingEmailService emails, String email, String name) throws Exception {
        post("/api/v1/auth/register", Map.of("email", email, "password", PASSWORD, "displayName", name));
        post("/api/v1/auth/verify-email", Map.of("token", emails.lastTokenTo(email)));
        var result = post("/api/v1/auth/login", Map.of("email", email, "password", PASSWORD)).andReturn();
        return sessionFrom(result.getResponse());
    }

    public void register(String email, String password, String name) throws Exception {
        post("/api/v1/auth/register", Map.of("email", email, "password", password, "displayName", name));
    }

    public record Session(Cookie access, Cookie refresh) {
    }

    public Session sessionFrom(MockHttpServletResponse response) {
        return new Session(response.getCookie("lifelab_access"), response.getCookie("lifelab_refresh"));
    }
}
