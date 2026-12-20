package com.lifelab.write;

import static com.lifelab.support.AuthTestSupport.PASSWORD;
import static com.lifelab.support.AuthTestSupport.uniqueEmail;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lifelab.support.AbstractIntegrationTest;
import com.lifelab.support.AuthTestSupport;
import com.lifelab.support.AuthTestSupport.Session;
import com.lifelab.support.CapturingEmailService;
import com.lifelab.support.TestImages;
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
import org.springframework.mock.web.MockMultipartFile;

class PostApiTest extends AbstractIntegrationTest {

    @Autowired
    CapturingEmailService emails;
    @Autowired
    JdbcTemplate jdbc;

    final ObjectMapper json = new ObjectMapper();
    AuthTestSupport api;
    Session ada;
    Session bob;

    @BeforeEach
    void setUp() throws Exception {
        api = new AuthTestSupport(mockMvc);
        ada = api.signUp(emails, uniqueEmail(), "Ada Lovelace");
        bob = api.signUp(emails, uniqueEmail(), "Bob Builder");
    }

    // ---------- helpers ----------

    static Map<String, Object> body(Object... kv) {
        Map<String, Object> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    JsonNode create(Session s, Object... kv) throws Exception {
        String res = api.post("/api/v1/posts", body(kv), s.access())
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(res);
    }

    JsonNode article(Session s, String title, String content) throws Exception {
        return create(s, "kind", "ARTICLE", "title", title, "content", content);
    }

    JsonNode update(Session s, JsonNode post, Object... kv) throws Exception {
        Map<String, Object> b = body("version", post.get("version").asLong());
        b.putAll(body(kv));
        String res = api.json(HttpMethod.PUT, "/api/v1/posts/" + post.get("id").asText(), b, s.access())
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(res);
    }

    JsonNode action(Session s, JsonNode post, String verb) throws Exception {
        String res = api.post("/api/v1/posts/" + post.get("id").asText() + "/" + verb, null, s.access())
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(res);
    }

    String url(JsonNode post) {
        return "/api/v1/posts/" + post.get("id").asText();
    }

    JsonNode list(Session s, String query) throws Exception {
        String res = api.get("/api/v1/posts" + query, s.access()).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(res);
    }

    String uploadCover(Session s) throws Exception {
        var file = new MockMultipartFile("file", "c.png", "image/png", TestImages.png(300, 200));
        String res = api.upload(HttpMethod.POST, "/api/v1/files", file, Map.of("purpose", "POST_COVER"), s.access())
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("id").asText();
    }

    boolean fileRowExists(String id) {
        return jdbc.queryForObject("select count(*) from stored_files where id = ?::uuid", Integer.class, id) > 0;
    }

    // ---------- create & update ----------

    @Test
    void anEmptyDraftCanBeCreatedAndCarriesSensibleDefaults() throws Exception {
        JsonNode p = create(ada, "kind", "ARTICLE");
        assertThat(p.get("status").asText()).isEqualTo("DRAFT");
        assertThat(p.get("title").asText()).isEmpty();
        assertThat(p.get("wordCount").asInt()).isZero();
        assertThat(p.get("version").asLong()).isZero();
        assertThat(p.get("mine").asBoolean()).isTrue();
        assertThat(p.get("author").get("displayName").asText()).isEqualTo("Ada Lovelace");
        assertThat(p.has("publishedAt")).isFalse();
    }

    @Test
    void savingDerivesExcerptWordCountReadingTimeAndNormalisesTags() throws Exception {
        JsonNode p = article(ada, "  On engines  ", "# Heading\n\nThe **analytical** engine weaves [algebraic](http://x) patterns.");
        JsonNode u = update(ada, p, "title", "  On engines  ", "subtitle", "  A note ", "content", "The **analytical** engine weaves algebraic patterns.",
                "category", "technology", "tags", List.of("Fin Tech", "history", "fin tech"));

        assertThat(u.get("title").asText()).isEqualTo("On engines");
        assertThat(u.get("subtitle").asText()).isEqualTo("A note");
        assertThat(u.get("wordCount").asInt()).isEqualTo(6);
        assertThat(u.get("readingMinutes").asInt()).isEqualTo(1);
        assertThat(u.get("excerpt").asText()).isEqualTo("The analytical engine weaves algebraic patterns.");
        assertThat(u.get("category").get("slug").asText()).isEqualTo("technology");
        assertThat(u.get("tags")).extracting(JsonNode::asText).containsExactly("fin-tech", "history"); // deduplicated, sorted
        assertThat(u.get("version").asLong()).isEqualTo(p.get("version").asLong() + 1);
    }

    @Test
    void aStaleVersionIsRejectedSoNothingIsSilentlyOverwritten() throws Exception {
        JsonNode p = article(ada, "T", "first");
        update(ada, p, "title", "T", "content", "second");

        api.json(HttpMethod.PUT, url(p), body("version", p.get("version").asLong(), "title", "T", "content", "lost update"), ada.access())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
        api.get(url(p), ada.access()).andExpect(jsonPath("$.content").value("second"));
    }

    @Test
    void inputIsValidated() throws Exception {
        api.post("/api/v1/posts", body("kind", "ARTICLE", "title", "x".repeat(201)), ada.access())
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        api.post("/api/v1/posts", body("title", "no kind"), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/posts", body("kind", "NEWSLETTER"), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/posts", body("kind", "ARTICLE", "tags", List.of("a", "b", "c", "d", "e", "f")), ada.access())
                .andExpect(status().isBadRequest());
        api.post("/api/v1/posts", body("kind", "ARTICLE", "tags", List.of("<script>")), ada.access())
                .andExpect(status().isBadRequest());
        api.post("/api/v1/posts", body("kind", "ARTICLE", "category", "nonsense"), ada.access())
                .andExpect(status().isBadRequest());
        api.post("/api/v1/posts", body("kind", "ARTICLE", "content", "x".repeat(100_001)), ada.access())
                .andExpect(status().isBadRequest());
        // a client can never set PUBLISHED by saving
        api.post("/api/v1/posts", body("kind", "ARTICLE", "status", "PUBLISHED"), ada.access())
                .andExpect(status().isBadRequest());
    }

    @Test
    void nulCharactersDoNotBreakSaving() throws Exception {
        JsonNode p = article(ada, "Nul\u0000 title", "body\u0000 text");
        assertThat(p.get("title").asText()).isEqualTo("Nul title");
        assertThat(p.get("content").asText()).isEqualTo("body text");
    }

    // ---------- status, publishing and privacy ----------

    @Test
    void draftsAndPrivatePostsAreInvisibleToEveryoneButTheAuthor() throws Exception {
        JsonNode p = article(ada, "Secret plans", "not for you");
        api.get(url(p), bob.access()).andExpect(status().isNotFound());
        api.get(url(p)).andExpect(status().isNotFound());

        JsonNode priv = update(ada, p, "title", "Secret plans", "content", "not for you", "status", "PRIVATE");
        assertThat(priv.get("status").asText()).isEqualTo("PRIVATE");
        api.get(url(p), bob.access()).andExpect(status().isNotFound());
        api.get(url(p)).andExpect(status().isNotFound());
        api.get(url(p), ada.access()).andExpect(status().isOk());
        api.get("/api/v1/posts/" + UUID.randomUUID(), ada.access()).andExpect(status().isNotFound());
    }

    @Test
    void publishingMakesAnArticlePublicAndUnpublishingTakesItBack() throws Exception {
        JsonNode p = article(ada, "Hello world", "My first public words.");
        JsonNode pub = action(ada, p, "publish");
        assertThat(pub.get("status").asText()).isEqualTo("PUBLISHED");
        assertThat(pub.has("publishedAt")).isTrue();

        api.get(url(p)) // anonymous
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Hello world"))
                .andExpect(jsonPath("$.mine").value(false))
                .andExpect(jsonPath("$.author.displayName").value("Ada Lovelace"))
                .andExpect(header().string("Cache-Control", containsString("private")))
                .andExpect(header().stringValues("Vary", hasItem("Cookie")));
        api.get(url(p), bob.access()).andExpect(status().isOk()).andExpect(jsonPath("$.mine").value(false));
        api.get(url(p), ada.access()).andExpect(jsonPath("$.mine").value(true));
        // the private listing never exposes someone else's post, even a published one
        assertThat(list(bob, "").get("totalItems").asInt()).isZero();

        String firstPublishedAt = pub.get("publishedAt").asText();
        assertThat(action(ada, p, "publish").get("publishedAt").asText()).isEqualTo(firstPublishedAt); // idempotent

        JsonNode back = action(ada, p, "unpublish");
        assertThat(back.get("status").asText()).isEqualTo("PRIVATE");
        api.get(url(p)).andExpect(status().isNotFound());
        assertThat(action(ada, p, "publish").get("publishedAt").asText()).isEqualTo(firstPublishedAt); // original date kept
    }

    @Test
    void onlyTheAuthorCanPublishUpdateOrDelete() throws Exception {
        JsonNode p = article(ada, "Mine", "words here");
        api.post(url(p) + "/publish", null, bob.access()).andExpect(status().isNotFound());
        api.post(url(p) + "/unpublish", null, bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, url(p), body("version", 0, "title", "Hacked"), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, url(p), null, bob.access()).andExpect(status().isNotFound());
        api.get(url(p), ada.access()).andExpect(jsonPath("$.title").value("Mine"));

        // and the public cannot either
        api.post(url(p) + "/publish", null).andExpect(status().isUnauthorized());
        api.json(HttpMethod.DELETE, url(p), null).andExpect(status().isUnauthorized());
    }

    @Test
    void publishingEnforcesBusinessRules() throws Exception {
        JsonNode empty = create(ada, "kind", "ARTICLE");
        api.post(url(empty) + "/publish", null, ada.access()).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE_VIOLATION"));
        JsonNode noBody = create(ada, "kind", "ARTICLE", "title", "Only a title");
        api.post(url(noBody) + "/publish", null, ada.access()).andExpect(status().isUnprocessableEntity());

        JsonNode journal = create(ada, "kind", "JOURNAL", "title", "Dear diary", "content", "today I wrote tests");
        api.post(url(journal) + "/publish", null, ada.access()).andExpect(status().isUnprocessableEntity());
        api.get(url(journal)).andExpect(status().isNotFound());
    }

    @Test
    void aPublishedArticleStaysValidWhileBeingEditedAndKeepsItsStatus() throws Exception {
        JsonNode pub = action(ada, article(ada, "Live", "some words"), "publish");

        // cannot blank it out or change status while live
        api.json(HttpMethod.PUT, url(pub), body("version", pub.get("version").asLong(), "title", "", "content", "x"), ada.access())
                .andExpect(status().isUnprocessableEntity());
        api.json(HttpMethod.PUT, url(pub), body("version", pub.get("version").asLong(), "title", "Live", "content", "x", "status", "DRAFT"), ada.access())
                .andExpect(status().isUnprocessableEntity());

        JsonNode edited = update(ada, pub, "title", "Live v2", "content", "more words now");
        assertThat(edited.get("status").asText()).isEqualTo("PUBLISHED");
        api.get(url(pub)).andExpect(jsonPath("$.title").value("Live v2"));
    }

    @Test
    void aJournalEntryCanNeverBePublicEvenWithDirectDatabaseAccess() throws Exception {
        JsonNode journal = create(ada, "kind", "JOURNAL", "content", "private thoughts");
        assertThatThrownBy(() -> jdbc.update(
                "update posts set status = 'PUBLISHED', published_at = now() where id = ?::uuid", journal.get("id").asText()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // ---------- covers ----------

    @Test
    void coversArePrivateUntilPublishedAndFollowThePostOnUnpublish() throws Exception {
        String coverId = uploadCover(ada);
        JsonNode p = create(ada, "kind", "ARTICLE", "title", "With cover", "content", "words", "coverFileId", coverId);
        String coverUrl = p.get("coverUrl").asText();
        assertThat(coverUrl).isEqualTo("/api/v1/files/" + coverId);

        api.get(coverUrl).andExpect(status().isNotFound());                          // private while a draft
        api.get(coverUrl, ada.access()).andExpect(status().isOk());
        action(ada, p, "publish");
        api.get(coverUrl).andExpect(status().isOk());                                 // public with the article
        action(ada, p, "unpublish");
        api.get(coverUrl).andExpect(status().isNotFound());                           // gone again
    }

    @Test
    void coverMustBeYoursOfTheRightKindAndUsedOnce() throws Exception {
        String bobsCover = uploadCover(bob);
        api.post("/api/v1/posts", body("kind", "ARTICLE", "coverFileId", bobsCover), ada.access()).andExpect(status().isNotFound());
        api.post("/api/v1/posts", body("kind", "ARTICLE", "coverFileId", UUID.randomUUID().toString()), ada.access())
                .andExpect(status().isNotFound());

        var avatar = new MockMultipartFile("file", "a.png", "image/png", TestImages.png(50, 50));
        api.upload(HttpMethod.PUT, "/api/v1/users/me/avatar", avatar, Map.of(), ada.access()).andExpect(status().isOk());
        String avatarId = jdbc.queryForObject("select id::text from stored_files where purpose = 'AVATAR' and owner_id = "
                + "(select user_id from user_profiles where avatar_file_id is not null and display_name = 'Ada Lovelace')::uuid", String.class);
        api.post("/api/v1/posts", body("kind", "ARTICLE", "coverFileId", avatarId), ada.access()).andExpect(status().isBadRequest());

        String mine = uploadCover(ada);
        create(ada, "kind", "ARTICLE", "coverFileId", mine);
        api.post("/api/v1/posts", body("kind", "ARTICLE", "coverFileId", mine), ada.access()).andExpect(status().isConflict());
    }

    @Test
    void replacingOrRemovingACoverAndDeletingAPostCleanUpTheFiles() throws Exception {
        String first = uploadCover(ada);
        String second = uploadCover(ada);
        JsonNode p = create(ada, "kind", "ARTICLE", "title", "T", "content", "words", "coverFileId", first);

        JsonNode swapped = update(ada, p, "title", "T", "content", "words", "coverFileId", second);
        assertThat(swapped.get("coverUrl").asText()).endsWith(second);
        assertThat(fileRowExists(first)).isFalse();
        assertThat(fileRowExists(second)).isTrue();

        JsonNode removed = update(ada, swapped, "title", "T", "content", "words");   // no coverFileId => cleared
        assertThat(removed.has("coverUrl")).isFalse();
        assertThat(fileRowExists(second)).isFalse();

        String third = uploadCover(ada);
        JsonNode withCover = update(ada, removed, "title", "T", "content", "words", "coverFileId", third);
        api.json(HttpMethod.DELETE, url(withCover), null, ada.access()).andExpect(status().isNoContent());
        assertThat(fileRowExists(third)).isFalse();
        api.get(url(withCover), ada.access()).andExpect(status().isNotFound());
    }

    @Test
    void aCoverAddedToAPublishedArticleBecomesPublicImmediately() throws Exception {
        JsonNode pub = action(ada, article(ada, "Live", "words"), "publish");
        String cover = uploadCover(ada);
        update(ada, pub, "title", "Live", "content", "words", "coverFileId", cover);
        api.get("/api/v1/files/" + cover).andExpect(status().isOk());
    }

    // ---------- listing ----------

    @Test
    void listingFiltersSearchesSortsAndPagesButOnlyOverMyOwnPosts() throws Exception {
        JsonNode a = create(ada, "kind", "ARTICLE", "title", "Banana bread", "content", "flour and sugar", "category", "lifestyle", "tags", List.of("baking", "food"));
        JsonNode b = create(ada, "kind", "ARTICLE", "title", "Zebra finance", "content", "interest rates", "category", "fintech", "tags", List.of("food"));
        action(ada, b, "publish");
        create(ada, "kind", "JOURNAL", "title", "Tuesday", "content", "100% tired_out", "status", "PRIVATE");
        create(bob, "kind", "ARTICLE", "title", "Banana from Bob", "content", "intruder");

        assertThat(list(ada, "").get("totalItems").asInt()).isEqualTo(3);
        assertThat(list(ada, "?kind=JOURNAL").get("totalItems").asInt()).isEqualTo(1);
        assertThat(list(ada, "?status=PUBLISHED").get("items").get(0).get("title").asText()).isEqualTo("Zebra finance");
        assertThat(list(ada, "?category=fintech").get("totalItems").asInt()).isEqualTo(1);
        assertThat(list(ada, "?tag=food").get("totalItems").asInt()).isEqualTo(2);
        assertThat(list(ada, "?tag=Food").get("totalItems").asInt()).isEqualTo(2);         // tag lookup is case-insensitive
        assertThat(list(ada, "?tag=never-used").get("totalItems").asInt()).isZero();
        assertThat(list(ada, "?q=banana").get("totalItems").asInt()).isEqualTo(1);          // never Bob's
        assertThat(list(ada, "?q=SUGAR").get("totalItems").asInt()).isEqualTo(1);           // searches content, any case
        assertThat(list(ada, "?q=100%").get("totalItems").asInt()).isEqualTo(1);          // % is literal, not a wildcard
        assertThat(list(ada, "?q=%").get("totalItems").asInt()).isEqualTo(1);             // ...so "%" alone matches only that one
        assertThat(list(ada, "?q=tired_out").get("totalItems").asInt()).isEqualTo(1);

        JsonNode byTitle = list(ada, "?sort=title&dir=asc");
        assertThat(byTitle.get("items")).extracting(n -> n.get("title").asText()).containsExactly("Banana bread", "Tuesday", "Zebra finance");

        JsonNode page1 = list(ada, "?sort=title&dir=asc&size=2&page=0");
        assertThat(page1.get("items")).hasSize(2);
        assertThat(page1.get("totalPages").asInt()).isEqualTo(2);
        assertThat(page1.get("last").asBoolean()).isFalse();
        assertThat(list(ada, "?sort=title&dir=asc&size=2&page=1").get("items")).hasSize(1);
        assertThat(list(ada, "?size=1000").get("size").asInt()).isEqualTo(50);               // clamped

        api.get("/api/v1/posts?sort=password", ada.access()).andExpect(status().isBadRequest());
        api.get("/api/v1/posts?category=nope", ada.access()).andExpect(status().isBadRequest());
        api.get("/api/v1/posts?kind=NOPE", ada.access()).andExpect(status().isBadRequest());
        assertThat(a.get("id").asText()).isNotBlank();
    }

    @Test
    void summariesNeverCarryTheFullContent() throws Exception {
        article(ada, "Long", "word ".repeat(500));
        JsonNode item = list(ada, "").get("items").get(0);
        assertThat(item.has("content")).isFalse();
        assertThat(item.get("wordCount").asInt()).isEqualTo(500);
        assertThat(item.get("readingMinutes").asInt()).isEqualTo(3);
        assertThat(item.get("excerpt").asText().length()).isLessThanOrEqualTo(201);
    }

    @Test
    void statsAndTagsCountOnlyMyOwnWork() throws Exception {
        JsonNode a = create(ada, "kind", "ARTICLE", "title", "A", "content", "one two three", "tags", List.of("shared", "mine"));
        action(ada, a, "publish");
        create(ada, "kind", "ARTICLE", "title", "B", "content", "four five");
        create(ada, "kind", "JOURNAL", "title", "C", "content", "six", "status", "PRIVATE");
        create(bob, "kind", "ARTICLE", "title", "Bob", "content", "x y z w", "tags", List.of("shared", "bobs-secret"));

        api.get("/api/v1/posts/stats", ada.access()).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.drafts").value(1))
                .andExpect(jsonPath("$.privatePosts").value(1))
                .andExpect(jsonPath("$.published").value(1))
                .andExpect(jsonPath("$.articles").value(2))
                .andExpect(jsonPath("$.journalEntries").value(1))
                .andExpect(jsonPath("$.totalWords").value(6));

        String tags = api.get("/api/v1/posts/tags", ada.access()).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(tags).contains("shared").contains("mine").doesNotContain("bobs-secret");
    }

    @Test
    void categoriesAreSeededAndNeedASession() throws Exception {
        api.get("/api/v1/posts/categories", ada.access()).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8))
                .andExpect(jsonPath("$[0].slug").value("technology"))
                .andExpect(jsonPath("$[1].slug").value("fintech"));
        api.get("/api/v1/posts/categories").andExpect(status().isUnauthorized());
        api.get("/api/v1/posts/stats").andExpect(status().isUnauthorized());
        api.get("/api/v1/posts/tags").andExpect(status().isUnauthorized());
        api.get("/api/v1/posts").andExpect(status().isUnauthorized());
    }

    @Test
    void writesNeedASessionAndTheCsrfPair() throws Exception {
        api.post("/api/v1/posts", body("kind", "ARTICLE")).andExpect(status().isUnauthorized());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/posts")
                        .contentType("application/json").content("{\"kind\":\"ARTICLE\"}").cookie(ada.access()))
                .andExpect(status().isForbidden());
    }

    // ---------- account deletion ----------

    @Test
    void deletingTheAccountRemovesItsPostsTagLinksAndCovers() throws Exception {
        String email = uniqueEmail();
        Session doomed = api.signUp(emails, email, "Doomed Writer");
        String cover = uploadCover(doomed);
        JsonNode p = create(doomed, "kind", "ARTICLE", "title", "Bye", "content", "words", "tags", List.of("goodbye"), "coverFileId", cover);
        UUID userId = jdbc.queryForObject("select id from users where email = ?", UUID.class, email);
        UUID postId = UUID.fromString(p.get("id").asText());
        JsonNode survivor = article(ada, "Survivor", "still here");

        api.json(HttpMethod.DELETE, "/api/v1/users/me", Map.of("password", PASSWORD), doomed.access()).andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("select count(*) from posts where author_id = ?", Integer.class, userId)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from post_tags where post_id = ?", Integer.class, postId)).isZero();
        assertThat(fileRowExists(cover)).isFalse();
        api.get(url(survivor), ada.access()).andExpect(status().isOk());
    }
}
