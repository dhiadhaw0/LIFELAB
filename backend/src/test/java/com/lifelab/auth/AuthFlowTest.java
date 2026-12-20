package com.lifelab.auth;

import static com.lifelab.support.AuthTestSupport.PASSWORD;
import static com.lifelab.support.AuthTestSupport.uniqueEmail;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lifelab.support.AbstractIntegrationTest;
import com.lifelab.support.AuthTestSupport;
import com.lifelab.support.AuthTestSupport.Session;
import com.lifelab.support.CapturingEmailService;
import jakarta.servlet.http.Cookie;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

class AuthFlowTest extends AbstractIntegrationTest {

    @Autowired
    CapturingEmailService emails;
    @Autowired
    JdbcTemplate jdbc;

    AuthTestSupport api;

    @BeforeEach
    void setUp() {
        api = new AuthTestSupport(mockMvc);
    }

    // ---------- helpers ----------

    private String registerAndVerify(String email) throws Exception {
        api.register(email, PASSWORD, "Test User");
        String token = emails.lastTokenTo(email);
        api.post("/api/v1/auth/verify-email", Map.of("token", token)).andExpect(status().isNoContent());
        return email;
    }

    private Session login(String email, String password) throws Exception {
        var result = api.post("/api/v1/auth/login", Map.of("email", email, "password", password))
                .andExpect(status().isOk()).andReturn();
        return api.sessionFrom(result.getResponse());
    }

    // ---------- registration & verification ----------

    @Test
    void registrationIsGenericAndRequiresVerificationBeforeLogin() throws Exception {
        String email = uniqueEmail();
        api.post("/api/v1/auth/register", Map.of("email", email, "password", PASSWORD, "displayName", "Ada"))
                .andExpect(status().isAccepted());

        assertThat(emails.lastTo(email)).isPresent();
        assertThat(emails.lastTo(email).get().subject()).contains("Confirm");
        // The password hash is never the password
        String stored = jdbc.queryForObject("select password_hash from users where email = ?", String.class, email);
        assertThat(stored).startsWith("$2").doesNotContain(PASSWORD);

        api.post("/api/v1/auth/login", Map.of("email", email, "password", PASSWORD))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("EMAIL_NOT_VERIFIED"));
    }

    @Test
    void emailAddressesAreCaseInsensitive() throws Exception {
        String email = uniqueEmail();
        registerAndVerify(email);
        api.post("/api/v1/auth/login", Map.of("email", email.toUpperCase(), "password", PASSWORD))
                .andExpect(status().isOk());
    }

    @Test
    void verificationTokenWorksOnceAndGarbageIsRejected() throws Exception {
        String email = uniqueEmail();
        api.register(email, PASSWORD, "Ada");
        String token = emails.lastTokenTo(email);

        api.post("/api/v1/auth/verify-email", Map.of("token", token)).andExpect(status().isNoContent());
        api.post("/api/v1/auth/verify-email", Map.of("token", token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
        api.post("/api/v1/auth/verify-email", Map.of("token", "nonsense"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void verificationTokenIsStoredHashedNotInPlainText() throws Exception {
        String email = uniqueEmail();
        api.register(email, PASSWORD, "Ada");
        String token = emails.lastTokenTo(email);
        Integer plain = jdbc.queryForObject("select count(*) from verification_tokens where token_hash = ?", Integer.class, token);
        assertThat(plain).isZero();
    }

    @Test
    void registeringAnExistingEmailLooksIdenticalAndNotifiesTheOwner() throws Exception {
        String email = uniqueEmail();
        registerAndVerify(email);

        api.post("/api/v1/auth/register", Map.of("email", email, "password", "another-pass-1", "displayName", "Impostor"))
                .andExpect(status().isAccepted());

        assertThat(jdbc.queryForObject("select count(*) from users where email = ?", Integer.class, email)).isEqualTo(1);
        assertThat(emails.lastTo(email).orElseThrow().subject()).contains("Someone tried to register");
        // original password still works, the impostor's does not
        login(email, PASSWORD);
        api.post("/api/v1/auth/login", Map.of("email", email, "password", "another-pass-1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registrationValidatesInput() throws Exception {
        api.post("/api/v1/auth/register", Map.of("email", "not-an-email", "password", "short", "displayName", "A"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[*].field").value(org.hamcrest.Matchers.containsInAnyOrder("email", "password", "displayName")));
    }

    @Test
    void resendVerificationIsSilentAndIssuesAFreshToken() throws Exception {
        String email = uniqueEmail();
        api.register(email, PASSWORD, "Ada");
        String first = emails.lastTokenTo(email);

        api.post("/api/v1/auth/resend-verification", Map.of("email", email)).andExpect(status().isAccepted());
        String second = emails.lastTokenTo(email);
        assertThat(second).isNotEqualTo(first);

        api.post("/api/v1/auth/verify-email", Map.of("token", first)).andExpect(status().isBadRequest()); // superseded
        api.post("/api/v1/auth/verify-email", Map.of("token", second)).andExpect(status().isNoContent());

        int before = emails.to("ghost-" + email).size();
        api.post("/api/v1/auth/resend-verification", Map.of("email", "ghost-" + email)).andExpect(status().isAccepted());
        assertThat(emails.to("ghost-" + email)).hasSize(before);
    }

    // ---------- login & session ----------

    @Test
    void loginSetsHardenedCookiesAndMeReturnsTheProfile() throws Exception {
        String email = registerAndVerify(uniqueEmail());

        var result = api.post("/api/v1/auth/login", Map.of("email", email, "password", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.displayName").value("Test User"))
                .andExpect(jsonPath("$.roles[0]").value("USER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn();

        var setCookies = result.getResponse().getHeaders("Set-Cookie");
        assertThat(setCookies).anyMatch(c -> c.startsWith("lifelab_access=") && c.contains("HttpOnly") && c.contains("SameSite=Lax"));
        assertThat(setCookies).anyMatch(c -> c.startsWith("lifelab_refresh=") && c.contains("HttpOnly")
                && c.contains("SameSite=Strict") && c.contains("Path=/api/v1/auth"));
        // tokens are never in the body
        assertThat(result.getResponse().getContentAsString()).doesNotContain("eyJ");

        Session s = api.sessionFrom(result.getResponse());
        api.get("/api/v1/users/me", s.access())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.emailVerified").value(true));
    }

    @Test
    void wrongPasswordAndUnknownEmailAreIndistinguishable() throws Exception {
        String email = registerAndVerify(uniqueEmail());

        String wrong = api.post("/api/v1/auth/login", Map.of("email", email, "password", "wrong-password-1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andReturn().getResponse().getContentAsString();
        String unknown = api.post("/api/v1/auth/login", Map.of("email", uniqueEmail(), "password", "wrong-password-1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andReturn().getResponse().getContentAsString();

        assertThat(strip(wrong)).isEqualTo(strip(unknown));
    }

    private static String strip(String problemJson) {
        return problemJson.replaceAll("\"timestamp\":\"[^\"]+\"", "");
    }

    @Test
    void protectedEndpointsRejectMissingAndForgedAccessTokens() throws Exception {
        api.get("/api/v1/users/me").andExpect(status().isUnauthorized());
        api.get("/api/v1/users/me", new Cookie("lifelab_access", "garbage")).andExpect(status().isUnauthorized());
        api.get("/api/v1/users/me", new Cookie("lifelab_access",
                "eyJhbGciOiJub25lIn0.eyJzdWIiOiIxMTExMTExMS0xMTExLTExMTEtMTExMS0xMTExMTExMTExMTEiLCJpc3MiOiJsaWZlbGFiIn0."))
                .andExpect(status().isUnauthorized());
    }

    // ---------- refresh rotation ----------

    @Test
    void refreshRotatesTokensAndReuseRevokesTheWholeFamily() throws Exception {
        String email = registerAndVerify(uniqueEmail());
        Session first = login(email, PASSWORD);

        var r1 = api.post("/api/v1/auth/refresh", null, first.refresh()).andExpect(status().isNoContent()).andReturn();
        Session second = api.sessionFrom(r1.getResponse());
        assertThat(second.refresh().getValue()).isNotEqualTo(first.refresh().getValue());
        api.get("/api/v1/users/me", second.access()).andExpect(status().isOk());

        // Replaying the already-used refresh token is treated as theft...
        api.post("/api/v1/auth/refresh", null, first.refresh())
                .andExpect(status().isUnauthorized())
                .andExpect(header().stringValues("Set-Cookie", hasItem(org.hamcrest.Matchers.containsString("Max-Age=0"))));
        // ...and kills the legitimate descendant too.
        api.post("/api/v1/auth/refresh", null, second.refresh()).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshWithoutOrWithUnknownCookieIsRejected() throws Exception {
        api.post("/api/v1/auth/refresh", null).andExpect(status().isUnauthorized());
        api.post("/api/v1/auth/refresh", null, new Cookie("lifelab_refresh", "made-up")).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshTokensAreStoredHashed() throws Exception {
        String email = registerAndVerify(uniqueEmail());
        Session s = login(email, PASSWORD);
        Integer plain = jdbc.queryForObject("select count(*) from refresh_tokens where token_hash = ?", Integer.class, s.refresh().getValue());
        assertThat(plain).isZero();
    }

    @Test
    void expiredRefreshTokenIsRejected() throws Exception {
        String email = registerAndVerify(uniqueEmail());
        Session s = login(email, PASSWORD);
        jdbc.update("update refresh_tokens set expires_at = now() - interval '1 minute' where user_id = (select id from users where email = ?)", email);
        api.post("/api/v1/auth/refresh", null, s.refresh()).andExpect(status().isUnauthorized());
    }

    @Test
    void disabledAccountCannotRefreshOrLogIn() throws Exception {
        String email = registerAndVerify(uniqueEmail());
        Session s = login(email, PASSWORD);
        jdbc.update("update users set enabled = false where email = ?", email);

        api.post("/api/v1/auth/refresh", null, s.refresh()).andExpect(status().isUnauthorized());
        api.post("/api/v1/auth/login", Map.of("email", email, "password", PASSWORD))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"));
        api.get("/api/v1/users/me", s.access()).andExpect(status().isUnauthorized());
    }

    // ---------- logout ----------

    @Test
    void logoutRevokesTheRefreshTokenAndClearsCookies() throws Exception {
        String email = registerAndVerify(uniqueEmail());
        Session s = login(email, PASSWORD);

        api.post("/api/v1/auth/logout", null, s.refresh())
                .andExpect(status().isNoContent())
                .andExpect(header().stringValues("Set-Cookie", hasItem(org.hamcrest.Matchers.containsString("lifelab_refresh=;"))));

        api.post("/api/v1/auth/refresh", null, s.refresh()).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutWithoutASessionStillSucceeds() throws Exception {
        api.post("/api/v1/auth/logout", null).andExpect(status().isNoContent());
    }

    // ---------- password reset ----------

    @Test
    void forgotPasswordIsSilentForUnknownAddresses() throws Exception {
        String ghost = uniqueEmail();
        api.post("/api/v1/auth/forgot-password", Map.of("email", ghost)).andExpect(status().isAccepted());
        assertThat(emails.to(ghost)).isEmpty();
    }

    @Test
    void passwordResetChangesThePasswordOnceAndSignsOutEverywhere() throws Exception {
        String email = registerAndVerify(uniqueEmail());
        Session old = login(email, PASSWORD);

        api.post("/api/v1/auth/forgot-password", Map.of("email", email)).andExpect(status().isAccepted());
        String token = emails.lastTokenTo(email);

        // weak new password rejected, token stays valid
        api.post("/api/v1/auth/reset-password", Map.of("token", token, "newPassword", "short"))
                .andExpect(status().isBadRequest());

        api.post("/api/v1/auth/reset-password", Map.of("token", token, "newPassword", "brand-new-pass-7"))
                .andExpect(status().isNoContent());
        api.post("/api/v1/auth/reset-password", Map.of("token", token, "newPassword", "yet-another-pass-8"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));

        api.post("/api/v1/auth/login", Map.of("email", email, "password", PASSWORD)).andExpect(status().isUnauthorized());
        login(email, "brand-new-pass-7");
        api.post("/api/v1/auth/refresh", null, old.refresh()).andExpect(status().isUnauthorized());
    }

    @Test
    void expiredResetTokenIsRejected() throws Exception {
        String email = registerAndVerify(uniqueEmail());
        api.post("/api/v1/auth/forgot-password", Map.of("email", email)).andExpect(status().isAccepted());
        String token = emails.lastTokenTo(email);
        jdbc.update("update password_reset_tokens set expires_at = now() - interval '1 minute'");
        api.post("/api/v1/auth/reset-password", Map.of("token", token, "newPassword", "brand-new-pass-7"))
                .andExpect(status().isBadRequest());
    }

    // ---------- CSRF ----------

    @Test
    void stateChangingRequestsWithoutAValidCsrfPairAreForbidden() throws Exception {
        String body = "{\"email\":\"a@example.com\",\"password\":\"x\"}";

        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(body)
                        .cookie(new Cookie("XSRF-TOKEN", "real")).header("X-XSRF-TOKEN", "forged"))
                .andExpect(status().isForbidden());

        // a cookie alone (what a cross-site form post would carry) is not enough
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(body)
                        .cookie(new Cookie("XSRF-TOKEN", "real")))
                .andExpect(status().isForbidden());
    }

    @Test
    void csrfEndpointIssuesAReadableCookie() throws Exception {
        var cookie = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/auth/csrf"))
                .andExpect(status().isNoContent())
                .andExpect(header().string("Set-Cookie", not(org.hamcrest.Matchers.containsString("HttpOnly"))))
                .andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertThat(cookie).isNotNull();
        assertThat(cookie.getValue()).isNotBlank();
    }
}
