package com.lifelab.connect;

import static com.lifelab.support.AuthTestSupport.PASSWORD;
import static com.lifelab.support.AuthTestSupport.uniqueEmail;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lifelab.support.AbstractIntegrationTest;
import com.lifelab.support.AuthTestSupport;
import com.lifelab.support.AuthTestSupport.Session;
import com.lifelab.support.CapturingEmailService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;

class ConnectApiTest extends AbstractIntegrationTest {

    @Autowired
    CapturingEmailService emails;
    @Autowired
    JdbcTemplate jdbc;

    final ObjectMapper json = new ObjectMapper();
    AuthTestSupport api;
    Session ada;
    Session bob;
    Session cleo;
    String adaId;
    String bobId;
    String cleoId;

    @BeforeEach
    void setUp() throws Exception {
        api = new AuthTestSupport(mockMvc);
        ada = api.signUp(emails, uniqueEmail(), "Ada Lovelace");
        bob = api.signUp(emails, uniqueEmail(), "Bob Builder");
        cleo = api.signUp(emails, uniqueEmail(), "Cleo Patra");
        adaId = read(ada, "/api/v1/users/me").get("id").asText();
        bobId = read(bob, "/api/v1/users/me").get("id").asText();
        cleoId = read(cleo, "/api/v1/users/me").get("id").asText();
    }

    // ---------- helpers ----------

    static Map<String, Object> body(Object... kv) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    JsonNode parse(String s) throws Exception {
        return json.readTree(s);
    }

    JsonNode read(Session s, String path) throws Exception {
        return parse(api.get(path, s.access()).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    JsonNode readAnon(String path) throws Exception {
        return parse(api.get(path).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    JsonNode post(Session s, String path, Map<String, Object> b, int expected) throws Exception {
        String r = api.post(path, b, s.access()).andExpect(status().is(expected)).andReturn().getResponse().getContentAsString();
        return r.isBlank() ? null : parse(r);
    }

    void put(Session s, String path, Map<String, Object> b, int expected) throws Exception {
        api.json(HttpMethod.PUT, path, b, s.access()).andExpect(status().is(expected));
    }

    void delete(Session s, String path, int expected) throws Exception {
        api.json(HttpMethod.DELETE, path, null, s.access()).andExpect(status().is(expected));
    }

    void makePublic(Session s, boolean value) throws Exception {
        put(s, "/api/v1/users/me/visibility", body("publicProfile", value), 200);
    }

    void follow(Session s, String userId) throws Exception {
        post(s, "/api/v1/follows", body("userId", userId), 204);
    }

    /** A published article; returns its id. */
    String article(Session s, String title) throws Exception {
        JsonNode p = post(s, "/api/v1/posts", body("kind", "ARTICLE", "title", title, "content", "Some words."), 201);
        String id = p.get("id").asText();
        post(s, "/api/v1/posts/" + id + "/publish", null, 200);
        return id;
    }

    void unpublish(Session s, String id) throws Exception {
        post(s, "/api/v1/posts/" + id + "/unpublish", null, 200);
    }

    String publicExperience(Session s, String title) throws Exception {
        return post(s, "/api/v1/experiences", body("title", title, "visibility", "PUBLIC", "location", "Lisbon"), 201).get("id").asText();
    }

    JsonNode like(Session s, String type, String id) throws Exception {
        return post(s, "/api/v1/likes", body("targetType", type, "targetId", id), 200);
    }

    JsonNode comment(Session s, String type, String id, String text) throws Exception {
        return post(s, "/api/v1/comments", body("targetType", type, "targetId", id, "body", text), 201);
    }

    JsonNode notifications(Session s) throws Exception {
        return read(s, "/api/v1/notifications?size=50");
    }

    List<String> names(JsonNode page) {
        List<String> out = new ArrayList<>();
        page.get("items").forEach(i -> out.add(i.get("displayName").asText()));
        return out;
    }

    List<String> titles(JsonNode page) {
        List<String> out = new ArrayList<>();
        page.get("items").forEach(i -> out.add(i.get("title").asText()));
        return out;
    }

    Session adminSession() throws Exception {
        String email = uniqueEmail();
        Session user = api.signUp(emails, email, "Admin Person");
        jdbc.update("insert into user_roles (user_id, role_id) select id, 2 from users where email = ?", email);
        // roles are read when a token is issued, so refresh to pick the new one up
        var refreshed = api.post("/api/v1/auth/refresh", null, user.refresh()).andReturn();
        return api.sessionFrom(refreshed.getResponse());
    }

    // ---------- access ----------

    @Test
    void writingNeedsASessionAndReadingPublicThingsDoesNot() throws Exception {
        api.get("/api/v1/profiles").andExpect(status().isUnauthorized());
        api.get("/api/v1/feed").andExpect(status().isUnauthorized());
        api.get("/api/v1/bookmarks").andExpect(status().isUnauthorized());
        api.get("/api/v1/notifications").andExpect(status().isUnauthorized());
        api.get("/api/v1/notifications/unread-count").andExpect(status().isUnauthorized());
        api.get("/api/v1/profiles/" + adaId + "/followers").andExpect(status().isUnauthorized());
        api.post("/api/v1/follows", body("userId", adaId)).andExpect(status().isUnauthorized());
        api.post("/api/v1/likes", body("targetType", "ARTICLE", "targetId", UUID.randomUUID())).andExpect(status().isUnauthorized());
        api.post("/api/v1/comments", body("targetType", "ARTICLE", "targetId", UUID.randomUUID(), "body", "hi")).andExpect(status().isUnauthorized());
        api.post("/api/v1/reports", body("targetType", "PROFILE", "targetId", adaId, "reason", "SPAM")).andExpect(status().isUnauthorized());
        api.get("/api/v1/admin/reports").andExpect(status().isUnauthorized());

        // anonymous readers get an answer (404 here, as nothing is public yet), never a 401
        api.get("/api/v1/profiles/" + adaId).andExpect(status().isNotFound());
        api.get("/api/v1/profiles/" + adaId + "/content").andExpect(status().isNotFound());
        api.get("/api/v1/comments?targetType=ARTICLE&targetId=" + UUID.randomUUID()).andExpect(status().isNotFound());
    }

    // ---------- profile visibility ----------

    @Test
    void aProfileIsPrivateUntilItsOwnerMakesItPublic() throws Exception {
        assertThat(read(ada, "/api/v1/users/me").get("publicProfile").asBoolean()).isFalse();
        api.get("/api/v1/profiles/" + adaId, ada.access()).andExpect(status().isNotFound()); // even for its owner

        makePublic(ada, true);
        assertThat(read(ada, "/api/v1/users/me").get("publicProfile").asBoolean()).isTrue();
        JsonNode p = readAnon("/api/v1/profiles/" + adaId);
        assertThat(p.get("displayName").asText()).isEqualTo("Ada Lovelace");
        assertThat(p.has("email")).isFalse();
        assertThat(p.get("followedByMe").asBoolean()).isFalse();
        assertThat(p.get("me").asBoolean()).isFalse();
        assertThat(read(ada, "/api/v1/profiles/" + adaId).get("me").asBoolean()).isTrue();

        makePublic(ada, false);
        api.get("/api/v1/profiles/" + adaId).andExpect(status().isNotFound());
        put(ada, "/api/v1/users/me/visibility", body(), 400);
    }

    @Test
    void theDirectoryListsOnlyPublicProfilesAndFindsThemByName() throws Exception {
        makePublic(ada, true);
        makePublic(bob, true);
        assertThat(names(read(cleo, "/api/v1/profiles?size=50"))).doesNotContain("Cleo Patra");
        String unique = UUID.randomUUID().toString().substring(0, 8); // the database is shared with other tests
        Session quentin = api.signUp(emails, uniqueEmail(), "Quentin " + unique);
        makePublic(quentin, true);
        assertThat(names(read(cleo, "/api/v1/profiles?q=" + unique.toUpperCase()))).containsExactly("Quentin " + unique);
        assertThat(names(read(cleo, "/api/v1/profiles?q=" + unique.substring(2, 6)))).containsExactly("Quentin " + unique);
        assertThat(names(read(cleo, "/api/v1/profiles?q=nobody-by-this-name"))).isEmpty();
        assertThat(names(read(cleo, "/api/v1/profiles?q=%25"))).isEmpty(); // a percent sign is text, not a wildcard

        String qid = read(quentin, "/api/v1/users/me").get("id").asText();
        follow(cleo, qid);
        JsonNode found = read(cleo, "/api/v1/profiles?q=" + unique);
        assertThat(found.get("items")).hasSize(1);
        assertThat(found.get("items").get(0).get("following").asBoolean()).isTrue();
        assertThat(found.toString()).doesNotContain("email");
        assertThat(read(quentin, "/api/v1/profiles?q=" + unique).get("items").get(0).get("me").asBoolean()).isTrue();
    }

    // ---------- follows ----------

    @Test
    void followingRules() throws Exception {
        makePublic(ada, true);
        makePublic(bob, true);
        post(ada, "/api/v1/follows", body("userId", adaId), 422); // not yourself
        post(bob, "/api/v1/follows", body("userId", cleoId), 404); // cleo is private
        post(bob, "/api/v1/follows", body("userId", UUID.randomUUID().toString()), 404);
        post(bob, "/api/v1/follows", body(), 400);

        follow(bob, adaId);
        follow(bob, adaId); // idempotent
        JsonNode p = read(bob, "/api/v1/profiles/" + adaId);
        assertThat(p.get("followers").asLong()).isEqualTo(1);
        assertThat(p.get("followedByMe").asBoolean()).isTrue();

        delete(bob, "/api/v1/follows?userId=" + adaId, 204);
        delete(bob, "/api/v1/follows?userId=" + adaId, 204); // nothing left to remove: still fine
        assertThat(read(bob, "/api/v1/profiles/" + adaId).get("followers").asLong()).isZero();
    }

    @Test
    void followerListsShowOnlyPeopleWhoArePublicButCountEveryone() throws Exception {
        makePublic(ada, true);
        makePublic(bob, true); // cleo follows too but keeps her profile private
        follow(bob, adaId);
        follow(cleo, adaId);

        assertThat(read(ada, "/api/v1/profiles/" + adaId).get("followers").asLong()).isEqualTo(2);
        JsonNode followers = read(ada, "/api/v1/profiles/" + adaId + "/followers");
        assertThat(names(followers)).containsExactly("Bob Builder");
        assertThat(followers.get("totalItems").asLong()).isEqualTo(2);

        assertThat(names(read(ada, "/api/v1/profiles/" + bobId + "/following"))).containsExactly("Ada Lovelace");
        api.get("/api/v1/profiles/" + cleoId + "/followers", ada.access()).andExpect(status().isNotFound());
    }

    // ---------- public content on a profile ----------

    @Test
    void aProfileShowsOnlyWhatItsOwnerMadePublic() throws Exception {
        makePublic(ada, true);
        String published = article(ada, "On engines");
        post(ada, "/api/v1/posts", body("kind", "ARTICLE", "title", "A draft", "content", "x"), 201);
        post(ada, "/api/v1/posts", body("kind", "JOURNAL", "title", "Dear diary", "content", "secret"), 201);
        publicExperience(ada, "Lisbon trip");
        post(ada, "/api/v1/experiences", body("title", "Private trip"), 201);

        JsonNode content = readAnon("/api/v1/profiles/" + adaId + "/content");
        assertThat(titles(content)).containsExactlyInAnyOrder("On engines", "Lisbon trip");
        assertThat(content.get("totalItems").asLong()).isEqualTo(2);
        assertThat(readAnon("/api/v1/profiles/" + adaId).get("publicItems").asLong()).isEqualTo(2);
        JsonNode first = content.get("items").get(0);
        assertThat(first.get("author").get("displayName").asText()).isEqualTo("Ada Lovelace");
        assertThat(first.get("author").has("email")).isFalse();
        assertThat(first.get("engagement").get("likes").asLong()).isZero();

        // unpublishing takes it off the profile at once
        unpublish(ada, published);
        assertThat(titles(readAnon("/api/v1/profiles/" + adaId + "/content"))).containsExactly("Lisbon trip");
    }

    @Test
    void contentIsOrderedNewestFirstAcrossKinds() throws Exception {
        makePublic(ada, true);
        String a1 = article(ada, "Oldest article");
        publicExperience(ada, "Latest experience"); // an experience is dated by its last change, which is now
        String a2 = article(ada, "Middle article");
        jdbc.update("update posts set published_at = now() - interval '3 days' where id = ?::uuid", a1);
        jdbc.update("update posts set published_at = now() - interval '1 day' where id = ?::uuid", a2);
        assertThat(titles(readAnon("/api/v1/profiles/" + adaId + "/content"))).containsExactly("Latest experience", "Middle article", "Oldest article");
        assertThat(readAnon("/api/v1/profiles/" + adaId + "/content?size=2&page=1").get("items")).hasSize(1);
        api.get("/api/v1/profiles/" + adaId + "/content?size=50&page=40").andExpect(status().isBadRequest());
    }

    // ---------- feed ----------

    @Test
    void theFeedHasWhatFollowedPublicPeopleMadePublic() throws Exception {
        makePublic(ada, true);
        makePublic(cleo, false);
        article(ada, "From Ada");
        publicExperience(cleo, "From Cleo, who is private");
        assertThat(read(bob, "/api/v1/feed").get("items")).isEmpty();

        follow(bob, adaId);
        JsonNode feed = read(bob, "/api/v1/feed");
        assertThat(titles(feed)).containsExactly("From Ada");
        assertThat(feed.get("items").get(0).get("engagement").get("liked").asBoolean()).isFalse();

        makePublic(ada, false); // going private takes her off everyone's feed, follow or not
        assertThat(read(bob, "/api/v1/feed").get("items")).isEmpty();
        makePublic(ada, true);
        assertThat(titles(read(bob, "/api/v1/feed"))).containsExactly("From Ada");

        delete(bob, "/api/v1/follows?userId=" + adaId, 204);
        assertThat(read(bob, "/api/v1/feed").get("items")).isEmpty();
        assertThat(read(ada, "/api/v1/feed").get("items")).isEmpty(); // nobody's own work is in their feed
    }

    // ---------- likes ----------

    @Test
    void likesAreCountedOncePerPersonAndTheAuthorIsToldOnce() throws Exception {
        String id = article(ada, "On engines");
        JsonNode first = like(bob, "ARTICLE", id);
        assertThat(first.get("likes").asLong()).isEqualTo(1);
        assertThat(first.get("liked").asBoolean()).isTrue();
        like(bob, "ARTICLE", id); // idempotent
        assertThat(like(cleo, "ARTICLE", id).get("likes").asLong()).isEqualTo(2);

        JsonNode n = notifications(ada);
        assertThat(n.get("totalItems").asLong()).isEqualTo(2);
        assertThat(n.get("items").get(0).get("type").asText()).isEqualTo("LIKED");
        assertThat(n.get("items").get(0).get("title").asText()).isEqualTo("On engines");

        delete(bob, "/api/v1/likes?targetType=ARTICLE&targetId=" + id, 204);
        delete(bob, "/api/v1/likes?targetType=ARTICLE&targetId=" + id, 204);
        like(bob, "ARTICLE", id); // liking again is not announced again
        assertThat(notifications(ada).get("totalItems").asLong()).isEqualTo(2);

        like(ada, "ARTICLE", id); // your own work: counted, but you are not told
        assertThat(notifications(ada).get("totalItems").asLong()).isEqualTo(2);
    }

    @Test
    void countsOfOneItemAreReadableByAnyone() throws Exception {
        String id = article(ada, "On engines");
        like(bob, "ARTICLE", id);
        comment(cleo, "ARTICLE", id, "Nice");
        post(bob, "/api/v1/bookmarks", body("targetType", "ARTICLE", "targetId", id), 204);

        JsonNode anon = readAnon("/api/v1/likes?targetType=ARTICLE&targetId=" + id);
        assertThat(anon.get("likes").asLong()).isEqualTo(1);
        assertThat(anon.get("comments").asLong()).isEqualTo(1);
        assertThat(anon.get("liked").asBoolean()).isFalse();
        JsonNode mine = read(bob, "/api/v1/likes?targetType=ARTICLE&targetId=" + id);
        assertThat(mine.get("liked").asBoolean()).isTrue();
        assertThat(mine.get("bookmarked").asBoolean()).isTrue();
        assertThat(read(cleo, "/api/v1/likes?targetType=ARTICLE&targetId=" + id).get("liked").asBoolean()).isFalse();

        unpublish(ada, id);
        api.get("/api/v1/likes?targetType=ARTICLE&targetId=" + id).andExpect(status().isNotFound());
    }

    @Test
    void onlyPublicContentCanBeLiked() throws Exception {
        JsonNode draft = post(ada, "/api/v1/posts", body("kind", "ARTICLE", "title", "Draft", "content", "x"), 201);
        post(bob, "/api/v1/likes", body("targetType", "ARTICLE", "targetId", draft.get("id").asText()), 404);
        JsonNode hidden = post(ada, "/api/v1/experiences", body("title", "Private trip"), 201);
        post(bob, "/api/v1/likes", body("targetType", "EXPERIENCE", "targetId", hidden.get("id").asText()), 404);
        post(bob, "/api/v1/likes", body("targetType", "ARTICLE", "targetId", UUID.randomUUID().toString()), 404);
        post(bob, "/api/v1/likes", body("targetType", "NOPE", "targetId", UUID.randomUUID().toString()), 400);

        String trip = publicExperience(ada, "Lisbon trip");
        assertThat(like(bob, "EXPERIENCE", trip).get("likes").asLong()).isEqualTo(1);
        assertThat(notifications(ada).get("items").get(0).get("targetType").asText()).isEqualTo("EXPERIENCE");
    }

    @Test
    void aLikeCanAlwaysBeTakenBackEvenAfterTheContentIsGone() throws Exception {
        String id = article(ada, "Soon unpublished");
        like(bob, "ARTICLE", id);
        unpublish(ada, id);
        delete(bob, "/api/v1/likes?targetType=ARTICLE&targetId=" + id, 204);
        assertThat(jdbc.queryForObject("select count(*) from content_likes where target_id = ?::uuid", Integer.class, id)).isZero();
    }

    // ---------- comments ----------

    @Test
    void commentsAreVisibleToAnyoneWhoCanReadTheContentAndTheAuthorIsTold() throws Exception {
        String id = article(ada, "On engines");
        JsonNode c = comment(bob, "ARTICLE", id, "  Lovely piece.  ");
        assertThat(c.get("body").asText()).isEqualTo("Lovely piece.");
        assertThat(c.get("mine").asBoolean()).isTrue();
        assertThat(c.get("author").get("displayName").asText()).isEqualTo("Bob Builder");
        comment(cleo, "ARTICLE", id, "I agree");

        JsonNode anon = readAnon("/api/v1/comments?targetType=ARTICLE&targetId=" + id);
        assertThat(anon.get("totalItems").asLong()).isEqualTo(2);
        assertThat(anon.get("items").get(0).get("body").asText()).isEqualTo("Lovely piece."); // oldest first
        assertThat(anon.get("items").get(0).get("mine").asBoolean()).isFalse();
        assertThat(anon.get("items").get(0).get("canDelete").asBoolean()).isFalse();
        assertThat(anon.toString()).doesNotContain("email");

        JsonNode asOwner = read(ada, "/api/v1/comments?targetType=ARTICLE&targetId=" + id);
        assertThat(asOwner.get("items").get(0).get("canDelete").asBoolean()).isTrue();
        assertThat(asOwner.get("items").get(0).get("mine").asBoolean()).isFalse();

        JsonNode n = notifications(ada);
        assertThat(n.get("totalItems").asLong()).isEqualTo(2);
        JsonNode byBob = null;
        for (JsonNode i : n.get("items")) {
            if (i.get("actor").get("displayName").asText().equals("Bob Builder")) {
                byBob = i;
            }
        }
        assertThat(byBob).isNotNull();
        assertThat(byBob.get("type").asText()).isEqualTo("COMMENTED");
        assertThat(byBob.get("excerpt").asText()).isEqualTo("Lovely piece.");

        comment(ada, "ARTICLE", id, "Thank you both"); // your own content: no notification to yourself
        assertThat(notifications(ada).get("totalItems").asLong()).isEqualTo(2);
    }

    @Test
    void commentValidationAndTargets() throws Exception {
        String id = article(ada, "On engines");
        post(bob, "/api/v1/comments", body("targetType", "ARTICLE", "targetId", id, "body", "   "), 400);
        post(bob, "/api/v1/comments", body("targetType", "ARTICLE", "targetId", id), 400);
        post(bob, "/api/v1/comments", body("targetType", "ARTICLE", "targetId", id, "body", "x".repeat(1001)), 400);
        comment(bob, "ARTICLE", id, "x".repeat(1000));
        // markup is only ever text: stored and returned as written, rendered escaped by the page
        assertThat(comment(bob, "ARTICLE", id, "<script>alert(1)</script>").get("body").asText()).isEqualTo("<script>alert(1)</script>");

        JsonNode draft = post(ada, "/api/v1/posts", body("kind", "ARTICLE", "title", "Draft", "content", "x"), 201);
        post(bob, "/api/v1/comments", body("targetType", "ARTICLE", "targetId", draft.get("id").asText(), "body", "hi"), 404);
        api.get("/api/v1/comments?targetType=ARTICLE&targetId=" + draft.get("id").asText()).andExpect(status().isNotFound());

        // when the content stops being public the thread goes with it
        unpublish(ada, id);
        api.get("/api/v1/comments?targetType=ARTICLE&targetId=" + id).andExpect(status().isNotFound());
    }

    @Test
    void whoCanRemoveAComment() throws Exception {
        String id = article(ada, "On engines");
        String byBob = comment(bob, "ARTICLE", id, "Mine").get("id").asText();
        String byCleo = comment(cleo, "ARTICLE", id, "Hers").get("id").asText();

        delete(cleo, "/api/v1/comments/" + byBob, 404); // a stranger to that comment cannot even tell it exists
        delete(bob, "/api/v1/comments/" + byBob, 204); // its author
        delete(ada, "/api/v1/comments/" + byCleo, 204); // the owner of the content
        delete(ada, "/api/v1/comments/" + byCleo, 404);
        assertThat(readAnon("/api/v1/comments?targetType=ARTICLE&targetId=" + id).get("items")).isEmpty();
    }

    // ---------- bookmarks ----------

    @Test
    void bookmarksArePrivateAndSurviveAContentThatDisappears() throws Exception {
        String id = article(ada, "On engines");
        String trip = publicExperience(ada, "Lisbon trip");
        post(bob, "/api/v1/bookmarks", body("targetType", "ARTICLE", "targetId", id), 204);
        post(bob, "/api/v1/bookmarks", body("targetType", "ARTICLE", "targetId", id), 204); // idempotent
        post(bob, "/api/v1/bookmarks", body("targetType", "EXPERIENCE", "targetId", trip), 204);

        JsonNode list = read(bob, "/api/v1/bookmarks");
        assertThat(list.get("totalItems").asLong()).isEqualTo(2);
        assertThat(list.get("items").get(0).get("card").get("title").asText()).isEqualTo("Lisbon trip"); // newest first
        assertThat(list.get("items").get(0).get("card").get("engagement").get("bookmarked").asBoolean()).isTrue();
        assertThat(read(cleo, "/api/v1/bookmarks").get("items")).isEmpty();
        assertThat(read(ada, "/api/v1/bookmarks").get("items")).isEmpty(); // not even the author sees who kept it

        unpublish(ada, id);
        JsonNode gone = null;
        for (JsonNode i : read(bob, "/api/v1/bookmarks").get("items")) {
            if (i.get("id").asText().equals(id)) {
                gone = i;
            }
        }
        assertThat(gone).isNotNull();
        assertThat(gone.get("available").asBoolean()).isFalse();
        assertThat(gone.has("card")).isFalse();

        delete(bob, "/api/v1/bookmarks?targetType=ARTICLE&targetId=" + id, 204);
        assertThat(read(bob, "/api/v1/bookmarks").get("totalItems").asLong()).isEqualTo(1);
        post(bob, "/api/v1/bookmarks", body("targetType", "ARTICLE", "targetId", id), 404); // no longer public
    }

    // ---------- notifications ----------

    @Test
    void aFollowIsAnnouncedOnceAndNotificationsBelongToTheirRecipient() throws Exception {
        makePublic(ada, true);
        makePublic(bob, true);
        follow(bob, adaId);
        delete(bob, "/api/v1/follows?userId=" + adaId, 204);
        follow(bob, adaId); // following again is not announced again
        makePublic(cleo, true);
        follow(cleo, adaId);

        JsonNode n = notifications(ada);
        assertThat(n.get("totalItems").asLong()).isEqualTo(2);
        JsonNode first = n.get("items").get(0);
        assertThat(first.get("type").asText()).isEqualTo("FOLLOWED");
        assertThat(first.get("actor").get("displayName").asText()).isEqualTo("Cleo Patra");
        assertThat(first.get("actor").get("profilePublic").asBoolean()).isTrue();
        assertThat(first.get("read").asBoolean()).isFalse();
        assertThat(first.has("targetId")).isFalse();
        assertThat(n.toString()).doesNotContain("email");

        assertThat(read(ada, "/api/v1/notifications/unread-count").get("count").asLong()).isEqualTo(2);
        String id = first.get("id").asText();
        put(bob, "/api/v1/notifications/" + id + "/read", null, 404);
        put(ada, "/api/v1/notifications/" + id + "/read", null, 204);
        assertThat(read(ada, "/api/v1/notifications/unread-count").get("count").asLong()).isEqualTo(1);
        assertThat(read(ada, "/api/v1/notifications?unreadOnly=true").get("items")).hasSize(1);

        post(ada, "/api/v1/notifications/read-all", null, 204);
        assertThat(read(ada, "/api/v1/notifications/unread-count").get("count").asLong()).isZero();
        assertThat(read(bob, "/api/v1/notifications").get("items")).isEmpty();
    }

    // ---------- reports ----------

    @Test
    void peopleCanReportWhatTheyCanSee() throws Exception {
        makePublic(ada, true);
        String id = article(ada, "On engines");
        String c = comment(bob, "ARTICLE", id, "Buy cheap watches").get("id").asText();

        post(cleo, "/api/v1/reports", body("targetType", "COMMENT", "targetId", c, "reason", "SPAM", "details", "  an ad  "), 201);
        post(cleo, "/api/v1/reports", body("targetType", "COMMENT", "targetId", c, "reason", "SPAM"), 409); // already open
        post(bob, "/api/v1/reports", body("targetType", "COMMENT", "targetId", c, "reason", "SPAM"), 422); // not your own
        post(cleo, "/api/v1/reports", body("targetType", "ARTICLE", "targetId", id, "reason", "OTHER"), 201);
        post(cleo, "/api/v1/reports", body("targetType", "PROFILE", "targetId", adaId, "reason", "HARASSMENT"), 201);
        post(ada, "/api/v1/reports", body("targetType", "PROFILE", "targetId", adaId, "reason", "SPAM"), 422);
        post(cleo, "/api/v1/reports", body("targetType", "PROFILE", "targetId", bobId, "reason", "SPAM"), 404); // bob is private
        post(cleo, "/api/v1/reports", body("targetType", "ARTICLE", "targetId", UUID.randomUUID().toString(), "reason", "SPAM"), 404);
        post(cleo, "/api/v1/reports", body("targetType", "ARTICLE", "targetId", id, "reason", "BORED"), 400);
        post(cleo, "/api/v1/reports", body("targetType", "ARTICLE", "targetId", id, "reason", "SPAM", "details", "d".repeat(501)), 400);
        assertThat(jdbc.queryForObject("select details from reports where target_id = ?::uuid and target_type = 'COMMENT'", String.class, c))
                .isEqualTo("an ad");
    }

    @Test
    void onlyAdministratorsReadAndCloseReports() throws Exception {
        String id = article(ada, "On engines");
        String c = comment(bob, "ARTICLE", id, "Buy cheap watches").get("id").asText();
        post(cleo, "/api/v1/reports", body("targetType", "COMMENT", "targetId", c, "reason", "SPAM"), 201);

        api.get("/api/v1/admin/reports", cleo.access()).andExpect(status().isForbidden());
        Session admin = adminSession();

        JsonNode report = reportAbout(admin, c);
        assertThat(report.get("preview").asText()).isEqualTo("Buy cheap watches");
        assertThat(report.get("reporter").get("displayName").asText()).isEqualTo("Cleo Patra");
        assertThat(report.get("status").asText()).isEqualTo("OPEN");
        String rid = report.get("id").asText();

        put(cleo, "/api/v1/admin/reports/" + rid, body("status", "RESOLVED", "removeComment", true, "note", "Spam"), 403);
        put(admin, "/api/v1/admin/reports/" + rid, body("status", "OPEN"), 400);
        put(admin, "/api/v1/admin/reports/" + rid, body("status", "RESOLVED", "removeComment", true, "note", "Spam"), 204);
        assertThat(readAnon("/api/v1/comments?targetType=ARTICLE&targetId=" + id).get("items")).isEmpty();
        put(admin, "/api/v1/admin/reports/" + rid, body("status", "DISMISSED"), 409);
        assertThat(read(admin, "/api/v1/admin/reports?status=RESOLVED").get("items").get(0).get("note").asText()).isEqualTo("Spam");

        // once handled, the same person may report again; dismissing leaves the comment alone
        String other = comment(bob, "ARTICLE", id, "More spam").get("id").asText();
        post(cleo, "/api/v1/reports", body("targetType", "COMMENT", "targetId", other, "reason", "SPAM"), 201);
        put(admin, "/api/v1/admin/reports/" + reportAbout(admin, other).get("id").asText(), body("status", "DISMISSED"), 204);
        assertThat(readAnon("/api/v1/comments?targetType=ARTICLE&targetId=" + id).get("items")).hasSize(1);

        // only comments can be removed through a report
        post(cleo, "/api/v1/reports", body("targetType", "ARTICLE", "targetId", id, "reason", "OTHER"), 201);
        put(admin, "/api/v1/admin/reports/" + reportAbout(admin, id).get("id").asText(), body("status", "RESOLVED", "removeComment", true), 422);
    }

    private JsonNode reportAbout(Session admin, String targetId) throws Exception {
        for (JsonNode r : read(admin, "/api/v1/admin/reports?size=50").get("items")) {
            if (r.get("targetId").asText().equals(targetId)) {
                return r;
            }
        }
        throw new AssertionError("No open report about " + targetId);
    }

    // ---------- database and account ----------

    @Test
    void theDatabaseRefusesSelfFollowsAndUnknownTypes() {
        UUID user = UUID.fromString(adaId);
        assertThatThrownBy(() -> jdbc.update("insert into follows (id, follower_id, followee_id) values (?, ?, ?)", UUID.randomUUID(), user, user))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("insert into content_likes (id, user_id, target_type, target_id) values (?, ?, 'BOOK', ?)",
                UUID.randomUUID(), user, UUID.randomUUID())).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("insert into comments (id, author_id, target_type, target_id, body) values (?, ?, 'ARTICLE', ?, '  ')",
                UUID.randomUUID(), user, UUID.randomUUID())).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void deletingAnAccountRemovesEverythingItDidInConnect() throws Exception {
        makePublic(ada, true);
        String id = article(ada, "On engines");
        String email = uniqueEmail();
        Session doomed = api.signUp(emails, email, "Doomed");
        UUID doomedId = jdbc.queryForObject("select id from users where email = ?", UUID.class, email);
        makePublic(doomed, true);
        follow(doomed, adaId);
        follow(bob, doomedId.toString());
        like(doomed, "ARTICLE", id);
        comment(doomed, "ARTICLE", id, "Bye");
        post(doomed, "/api/v1/bookmarks", body("targetType", "ARTICLE", "targetId", id), 204);
        post(doomed, "/api/v1/reports", body("targetType", "ARTICLE", "targetId", id, "reason", "SPAM"), 201);
        assertThat(notifications(ada).get("totalItems").asLong()).isEqualTo(3);

        api.json(HttpMethod.DELETE, "/api/v1/users/me", Map.of("password", PASSWORD), doomed.access()).andExpect(status().isNoContent());

        for (String sql : List.of(
                "select count(*) from follows where follower_id = ? or followee_id = ?",
                "select count(*) from content_likes where user_id = ? and ? is not null",
                "select count(*) from comments where author_id = ? and ? is not null",
                "select count(*) from bookmarks where user_id = ? and ? is not null",
                "select count(*) from reports where reporter_id = ? and ? is not null",
                "select count(*) from notifications where recipient_id = ? or actor_id = ?")) {
            assertThat(jdbc.queryForObject(sql, Integer.class, doomedId, doomedId)).as(sql).isZero();
        }
        assertThat(notifications(ada).get("totalItems").asLong()).isZero(); // what they did is gone, and so is its announcement
        assertThat(readAnon("/api/v1/comments?targetType=ARTICLE&targetId=" + id).get("items")).isEmpty();
        api.get("/api/v1/profiles/" + doomedId).andExpect(status().isNotFound());
        assertThat(read(ada, "/api/v1/profiles/" + adaId).get("followers").asLong()).isZero();
    }
}
