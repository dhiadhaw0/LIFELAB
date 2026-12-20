package com.lifelab.auth;

import static com.lifelab.support.AuthTestSupport.PASSWORD;
import static com.lifelab.support.AuthTestSupport.uniqueEmail;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lifelab.support.AbstractIntegrationTest;
import com.lifelab.support.AuthTestSupport;
import com.lifelab.support.AuthTestSupport.Session;
import com.lifelab.support.CapturingEmailService;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** Role-based access control, proven through a test-only @PreAuthorize("hasRole('ADMIN')") endpoint. */
class AuthorizationTest extends AbstractIntegrationTest {

    @Autowired
    CapturingEmailService emails;
    @Autowired
    JdbcTemplate jdbc;

    private Session verifiedSession(AuthTestSupport api, String email) throws Exception {
        api.register(email, PASSWORD, "Role Tester");
        api.post("/api/v1/auth/verify-email", Map.of("token", emails.lastTokenTo(email)));
        var r = api.post("/api/v1/auth/login", Map.of("email", email, "password", PASSWORD)).andReturn();
        return api.sessionFrom(r.getResponse());
    }

    @Test
    void anonymousGets401OrdinaryUserGets403AdminGets200() throws Exception {
        AuthTestSupport api = new AuthTestSupport(mockMvc);
        String email = uniqueEmail();
        Session user = verifiedSession(api, email);

        api.get("/api/v1/_probe/admin").andExpect(status().isUnauthorized());
        api.get("/api/v1/_probe/admin", user.access())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));

        jdbc.update("insert into user_roles (user_id, role_id) select id, 2 from users where email = ?", email);
        // roles are read at token issue time, so the new role applies after the next login or refresh
        var refreshed = api.post("/api/v1/auth/refresh", null, user.refresh()).andReturn();
        Session admin = api.sessionFrom(refreshed.getResponse());
        api.get("/api/v1/_probe/admin", admin.access()).andExpect(status().isOk());
    }
}
