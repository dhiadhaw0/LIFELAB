package com.lifelab.storage;

import static com.lifelab.support.AuthTestSupport.PASSWORD;
import static com.lifelab.support.AuthTestSupport.uniqueEmail;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lifelab.storage.service.FileStorage;
import com.lifelab.storage.service.ObjectNotFoundException;
import com.lifelab.support.AbstractIntegrationTest;
import com.lifelab.support.AuthTestSupport;
import com.lifelab.support.AuthTestSupport.Session;
import com.lifelab.support.CapturingEmailService;
import com.lifelab.support.TestImages;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

class FileAndProfileTest extends AbstractIntegrationTest {

    @Autowired
    CapturingEmailService emails;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    FileStorage storage;

    final ObjectMapper json = new ObjectMapper();
    AuthTestSupport api;

    @BeforeEach
    void setUp() {
        api = new AuthTestSupport(mockMvc);
    }

    private static MockMultipartFile image(String name, String contentType, byte[] bytes) {
        return new MockMultipartFile("file", name, contentType, bytes);
    }

    private JsonNode body(MvcResult r) throws Exception {
        return json.readTree(r.getResponse().getContentAsString());
    }

    private UUID idFromUrl(String url) {
        return UUID.fromString(url.substring(url.lastIndexOf('/') + 1));
    }

    private boolean blobExists(UUID fileId) {
        String key = jdbc.queryForList("select storage_key from stored_files where id = ?", String.class, fileId)
                .stream().findFirst().orElse(null);
        return key != null && blobExistsByKey(key);
    }

    private boolean blobExistsByKey(String key) {
        try (var in = storage.open(key)) {
            return true;
        } catch (ObjectNotFoundException e) {
            return false;
        } catch (java.io.IOException e) {
            return true;
        }
    }

    // ---------- profile ----------

    @Test
    void profileCanBeUpdatedAndIsValidated() throws Exception {
        Session s = api.signUp(emails, uniqueEmail(), "Ada");

        api.json(HttpMethod.PUT, "/api/v1/users/me", Map.of("displayName", "  Ada Lovelace  ", "bio", "  Mathematician  "), s.access())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Ada Lovelace"))
                .andExpect(jsonPath("$.bio").value("Mathematician"));
        api.get("/api/v1/users/me", s.access()).andExpect(jsonPath("$.displayName").value("Ada Lovelace"));

        api.json(HttpMethod.PUT, "/api/v1/users/me", Map.of("displayName", "Ada", "bio", "  "), s.access())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").doesNotExist()); // nulls are omitted from responses

        api.json(HttpMethod.PUT, "/api/v1/users/me", Map.of("displayName", "A", "bio", "x".repeat(501)), s.access())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[*].field").value(org.hamcrest.Matchers.containsInAnyOrder("displayName", "bio")));
    }

    @Test
    void profileEndpointsRequireAuthentication() throws Exception {
        api.json(HttpMethod.PUT, "/api/v1/users/me", Map.of("displayName", "Nope")).andExpect(status().isUnauthorized());
        api.upload(HttpMethod.PUT, "/api/v1/users/me/avatar", image("a.png", "image/png", TestImages.png(10, 10)), Map.of())
                .andExpect(status().isUnauthorized());
    }

    // ---------- avatar ----------

    @Test
    void avatarIsReencodedSquaredPublicAndReplacingItDeletesTheOldOne() throws Exception {
        Session s = api.signUp(emails, uniqueEmail(), "Grace");

        MvcResult first = api.upload(HttpMethod.PUT, "/api/v1/users/me/avatar",
                        image("me.png", "image/png", TestImages.png(900, 600)), Map.of(), s.access())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avatarUrl").exists())
                .andReturn();
        String url1 = body(first).get("avatarUrl").asText();
        UUID id1 = idFromUrl(url1);
        var row = jdbc.queryForMap("select width, height, content_type, visibility, purpose from stored_files where id = ?", id1);
        assertThat(row).containsEntry("width", 512).containsEntry("height", 512)
                .containsEntry("content_type", "image/png").containsEntry("visibility", "PUBLIC").containsEntry("purpose", "AVATAR");

        // Avatars are public: no login needed, cacheable, and safely framed.
        api.get(url1)
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("Cache-Control", containsString("public")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Content-Security-Policy", containsString("sandbox")));

        // Replace with a JPEG: the old file disappears from the database and from storage.
        MvcResult second = api.upload(HttpMethod.PUT, "/api/v1/users/me/avatar",
                        image("me.jpg", "image/jpeg", TestImages.jpeg(300, 300)), Map.of(), s.access())
                .andExpect(status().isOk()).andReturn();
        String url2 = body(second).get("avatarUrl").asText();
        assertThat(url2).isNotEqualTo(url1);
        assertThat(blobExists(id1)).isFalse();
        assertThat(jdbc.queryForObject("select count(*) from stored_files where id = ?", Integer.class, id1)).isZero();
        api.get(url1).andExpect(status().isNotFound());
        api.get(url2).andExpect(status().isOk()).andExpect(header().string("Content-Type", "image/jpeg"));

        // Remove it entirely.
        UUID id2 = idFromUrl(url2);
        api.json(HttpMethod.DELETE, "/api/v1/users/me/avatar", null, s.access())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avatarUrl").doesNotExist());
        assertThat(blobExists(id2)).isFalse();
        api.get(url2).andExpect(status().isNotFound());
    }

    @Test
    void avatarUploadsAreVerifiedByContentNotByClaimedType() throws Exception {
        Session s = api.signUp(emails, uniqueEmail(), "Alan");

        // HTML/script labelled as an image
        api.upload(HttpMethod.PUT, "/api/v1/users/me/avatar",
                        image("x.png", "image/png", "<script>alert(1)</script>".getBytes()), Map.of(), s.access())
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
        // genuine image labelled as something else is accepted: the bytes decide
        api.upload(HttpMethod.PUT, "/api/v1/users/me/avatar",
                        image("x.txt", "text/plain", TestImages.png(64, 64)), Map.of(), s.access())
                .andExpect(status().isOk());
        // valid signature, corrupt body
        byte[] corrupt = new byte[400];
        corrupt[0] = (byte) 0xFF;
        corrupt[1] = (byte) 0xD8;
        corrupt[2] = (byte) 0xFF;
        api.upload(HttpMethod.PUT, "/api/v1/users/me/avatar", image("x.jpg", "image/jpeg", corrupt), Map.of(), s.access())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_FILE"));
        // empty
        api.upload(HttpMethod.PUT, "/api/v1/users/me/avatar", image("x.png", "image/png", new byte[0]), Map.of(), s.access())
                .andExpect(status().isBadRequest());
        // too large (avatar limit is 5 MB)
        api.upload(HttpMethod.PUT, "/api/v1/users/me/avatar",
                        image("big.png", "image/png", new byte[5 * 1024 * 1024 + 1]), Map.of(), s.access())
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.code").value("PAYLOAD_TOO_LARGE"));
        // a failed upload never leaves an avatar behind
        api.get("/api/v1/users/me", s.access()).andExpect(jsonPath("$.avatarUrl").exists()); // from the valid one above
    }

    @Test
    void exifLocationDataNeverReachesStorage() throws Exception {
        Session s = api.signUp(emails, uniqueEmail(), "Exif");
        String secret = "GPS-LAT-48.8584-SERIAL-ABC123";
        byte[] tagged = TestImages.withExif(TestImages.jpeg(300, 300), TestImages.exifWithSecret(secret));

        MvcResult r = api.upload(HttpMethod.POST, "/api/v1/files", image("p.jpg", "image/jpeg", tagged),
                Map.of("purpose", "POST_COVER"), s.access()).andExpect(status().isCreated()).andReturn();
        UUID id = UUID.fromString(body(r).get("id").asText());
        String key = jdbc.queryForObject("select storage_key from stored_files where id = ?", String.class, id);
        try (var in = storage.open(key)) {
            assertThat(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.ISO_8859_1)).doesNotContain(secret);
        }
    }

    // ---------- generic files & ownership ----------

    @Test
    void privateFilesAreVisibleOnlyToTheirOwner() throws Exception {
        Session owner = api.signUp(emails, uniqueEmail(), "Owner");
        Session other = api.signUp(emails, uniqueEmail(), "Other");

        MvcResult r = api.upload(HttpMethod.POST, "/api/v1/files", image("c.png", "image/png", TestImages.png(400, 300)),
                Map.of("purpose", "POST_COVER"), owner.access())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.visibility").value("PRIVATE"))
                .andExpect(jsonPath("$.purpose").value("POST_COVER"))
                .andExpect(jsonPath("$.storageKey").doesNotExist())
                .andReturn();
        String url = body(r).get("url").asText();
        UUID id = idFromUrl(url);

        api.get(url, owner.access())
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("private")))
                .andExpect(header().stringValues("Vary", org.hamcrest.Matchers.hasItem("Cookie")));
        // anyone else, signed in or not, gets the same answer as for a file that does not exist
        api.get(url, other.access()).andExpect(status().isNotFound());
        api.get(url).andExpect(status().isNotFound());
        api.get("/api/v1/files/" + UUID.randomUUID(), owner.access()).andExpect(status().isNotFound());

        // another user cannot delete it either, and it survives the attempt
        api.json(HttpMethod.DELETE, "/api/v1/files/" + id, null, other.access()).andExpect(status().isNotFound());
        assertThat(blobExists(id)).isTrue();
        api.get(url, owner.access()).andExpect(status().isOk());

        api.json(HttpMethod.DELETE, "/api/v1/files/" + id, null, owner.access()).andExpect(status().isNoContent());
        assertThat(blobExists(id)).isFalse();
        api.get(url, owner.access()).andExpect(status().isNotFound());
    }

    @Test
    void filesNeverExposeStoragePaths() throws Exception {
        Session s = api.signUp(emails, uniqueEmail(), "Paths");
        MvcResult r = api.upload(HttpMethod.POST, "/api/v1/files", image("../../../etc/passwd.png", "image/png", TestImages.png(40, 40)),
                Map.of("purpose", "PROJECT_IMAGE"), s.access()).andExpect(status().isCreated()).andReturn();
        String response = r.getResponse().getContentAsString();
        assertThat(response).doesNotContain("uploads").doesNotContain("test-uploads").doesNotContain("etc/passwd").doesNotContain("project_image/");
        UUID id = UUID.fromString(body(r).get("id").asText());
        String key = jdbc.queryForObject("select storage_key from stored_files where id = ?", String.class, id);
        assertThat(key).isEqualTo("project_image/" + id + ".png"); // generated, never derived from the filename
        assertThat(jdbc.queryForObject("select original_filename from stored_files where id = ?", String.class, id))
                .isEqualTo("passwd.png"); // path components stripped from the display name
    }

    @Test
    void pdfAttachmentsAreAcceptedButOnlyRealPdfs() throws Exception {
        Session s = api.signUp(emails, uniqueEmail(), "Pdf");
        byte[] pdf = "%PDF-1.4\n1 0 obj<<>>endobj\ntrailer<<>>\n%%EOF".getBytes();

        MvcResult r = api.upload(HttpMethod.POST, "/api/v1/files", image("doc.pdf", "application/pdf", pdf),
                Map.of("purpose", "ATTACHMENT"), s.access()).andExpect(status().isCreated()).andReturn();
        api.get(body(r).get("url").asText(), s.access())
                .andExpect(status().isOk()).andExpect(header().string("Content-Type", "application/pdf"));

        api.upload(HttpMethod.POST, "/api/v1/files", image("doc.pdf", "application/pdf", "just text".getBytes()),
                Map.of("purpose", "ATTACHMENT"), s.access()).andExpect(status().isUnsupportedMediaType());
        // PDFs are not accepted where an image is expected
        api.upload(HttpMethod.POST, "/api/v1/files", image("doc.pdf", "application/pdf", pdf),
                Map.of("purpose", "POST_COVER"), s.access()).andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void genericUploadRejectsAvatarPurposeUnknownPurposeAndAnonymousCallers() throws Exception {
        Session s = api.signUp(emails, uniqueEmail(), "Purpose");
        var png = image("a.png", "image/png", TestImages.png(40, 40));

        api.upload(HttpMethod.POST, "/api/v1/files", png, Map.of("purpose", "AVATAR"), s.access()).andExpect(status().isBadRequest());
        api.upload(HttpMethod.POST, "/api/v1/files", png, Map.of("purpose", "SOMETHING_ELSE"), s.access()).andExpect(status().isBadRequest());
        api.upload(HttpMethod.POST, "/api/v1/files", png, Map.of("purpose", "POST_COVER")).andExpect(status().isUnauthorized());
    }

    @Test
    void uploadsRequireTheCsrfPair() throws Exception {
        Session s = api.signUp(emails, uniqueEmail(), "Csrf");
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .multipart("/api/v1/files").file(image("a.png", "image/png", TestImages.png(40, 40)))
                        .param("purpose", "POST_COVER").cookie(s.access()))
                .andExpect(status().isForbidden());
    }

    // ---------- change password ----------

    @Test
    void changingPasswordEndsOtherSessionsButKeepsThisOne() throws Exception {
        String email = uniqueEmail();
        Session phone = api.signUp(emails, email, "Pat");
        Session laptop = api.sessionFrom(api.post("/api/v1/auth/login", Map.of("email", email, "password", PASSWORD))
                .andReturn().getResponse());

        // wrong current password: a 400 (not 401!), and the session stays valid
        api.post("/api/v1/auth/change-password", Map.of("currentPassword", "not-my-password-1", "newPassword", "a-fresh-pass-42"), laptop.access())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CURRENT_PASSWORD"));
        api.get("/api/v1/users/me", laptop.access()).andExpect(status().isOk());

        api.post("/api/v1/auth/change-password", Map.of("currentPassword", PASSWORD, "newPassword", PASSWORD), laptop.access())
                .andExpect(status().isUnprocessableEntity());
        api.post("/api/v1/auth/change-password", Map.of("currentPassword", PASSWORD, "newPassword", "weak"), laptop.access())
                .andExpect(status().isBadRequest());

        MvcResult ok = api.post("/api/v1/auth/change-password",
                Map.of("currentPassword", PASSWORD, "newPassword", "a-fresh-pass-42"), laptop.access())
                .andExpect(status().isNoContent()).andReturn();
        Session renewed = api.sessionFrom(ok.getResponse());
        assertThat(renewed.refresh()).isNotNull();

        api.post("/api/v1/auth/refresh", null, phone.refresh()).andExpect(status().isUnauthorized());   // other device signed out
        api.post("/api/v1/auth/refresh", null, laptop.refresh()).andExpect(status().isUnauthorized());  // old family revoked
        api.post("/api/v1/auth/refresh", null, renewed.refresh()).andExpect(status().isNoContent());     // this device continues
        api.post("/api/v1/auth/login", Map.of("email", email, "password", PASSWORD)).andExpect(status().isUnauthorized());
        api.post("/api/v1/auth/login", Map.of("email", email, "password", "a-fresh-pass-42")).andExpect(status().isOk());
    }

    @Test
    void changePasswordRequiresASession() throws Exception {
        api.post("/api/v1/auth/change-password", Map.of("currentPassword", PASSWORD, "newPassword", "a-fresh-pass-42"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- account deletion ----------

    @Test
    void deletingAnAccountRemovesEverythingItOwnsAndNothingElse() throws Exception {
        String email = uniqueEmail();
        Session doomed = api.signUp(emails, email, "Doomed");
        Session bystander = api.signUp(emails, uniqueEmail(), "Bystander");

        MvcResult avatar = api.upload(HttpMethod.PUT, "/api/v1/users/me/avatar", image("a.png", "image/png", TestImages.png(100, 100)),
                Map.of(), doomed.access()).andExpect(status().isOk()).andReturn();
        MvcResult cover = api.upload(HttpMethod.POST, "/api/v1/files", image("c.png", "image/png", TestImages.png(100, 100)),
                Map.of("purpose", "POST_COVER"), doomed.access()).andExpect(status().isCreated()).andReturn();
        MvcResult keep = api.upload(HttpMethod.POST, "/api/v1/files", image("k.png", "image/png", TestImages.png(100, 100)),
                Map.of("purpose", "POST_COVER"), bystander.access()).andExpect(status().isCreated()).andReturn();
        UUID avatarId = idFromUrl(body(avatar).get("avatarUrl").asText());
        UUID coverId = UUID.fromString(body(cover).get("id").asText());
        UUID keepId = UUID.fromString(body(keep).get("id").asText());
        UUID userId = UUID.fromString(jdbc.queryForObject("select id::text from users where email = ?", String.class, email));

        // wrong password: nothing happens
        api.json(HttpMethod.DELETE, "/api/v1/users/me", Map.of("password", "wrong-password-1"), doomed.access())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CURRENT_PASSWORD"));
        api.get("/api/v1/users/me", doomed.access()).andExpect(status().isOk());

        api.json(HttpMethod.DELETE, "/api/v1/users/me", Map.of("password", PASSWORD), doomed.access())
                .andExpect(status().isNoContent())
                .andExpect(header().stringValues("Set-Cookie", org.hamcrest.Matchers.hasItem(containsString("Max-Age=0"))));

        for (String table : new String[] {"users", "user_profiles", "refresh_tokens", "verification_tokens", "stored_files", "user_roles"}) {
            String column = table.equals("users") ? "id" : "user_id";
            if (table.equals("stored_files")) {
                column = "owner_id";
            }
            assertThat(jdbc.queryForObject("select count(*) from " + table + " where " + column + " = ?", Integer.class, userId))
                    .as(table).isZero();
        }
        assertThat(blobExistsByKey("avatar/" + avatarId + ".png")).isFalse();
        assertThat(blobExistsByKey("post_cover/" + coverId + ".png")).isFalse();

        // the old access token and credentials are dead
        api.get("/api/v1/users/me", doomed.access()).andExpect(status().isUnauthorized());
        api.post("/api/v1/auth/login", Map.of("email", email, "password", PASSWORD)).andExpect(status().isUnauthorized());
        api.post("/api/v1/auth/refresh", null, doomed.refresh()).andExpect(status().isUnauthorized());

        // someone else's data is untouched
        assertThat(blobExistsByKey("post_cover/" + keepId + ".png")).isTrue();
        api.get("/api/v1/files/" + keepId, bystander.access()).andExpect(status().isOk());
    }
}
