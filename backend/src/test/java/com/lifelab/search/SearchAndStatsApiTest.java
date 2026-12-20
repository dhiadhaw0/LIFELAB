package com.lifelab.search;

import static com.lifelab.support.AuthTestSupport.uniqueEmail;
import static org.assertj.core.api.Assertions.assertThat;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class SearchAndStatsApiTest extends AbstractIntegrationTest {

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

    JsonNode read(Session s, String path) throws Exception {
        return json.readTree(api.get(path, s.access()).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    JsonNode create(Session s, String path, Map<String, Object> b) throws Exception {
        return json.readTree(api.post(path, b, s.access()).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }

    JsonNode search(Session s, String q) throws Exception {
        return read(s, "/api/v1/search?q=" + q + "&size=50");
    }

    List<String> kinds(JsonNode page) {
        List<String> out = new ArrayList<>();
        page.get("items").forEach(i -> out.add(i.get("kind").asText()));
        return out;
    }

    List<String> titles(JsonNode page) {
        List<String> out = new ArrayList<>();
        page.get("items").forEach(i -> out.add(i.get("title").asText()));
        return out;
    }

    String article(Session s, String title, String content, boolean publish) throws Exception {
        String id = create(s, "/api/v1/posts", body("kind", "ARTICLE", "title", title, "content", content)).get("id").asText();
        if (publish) {
            api.post("/api/v1/posts/" + id + "/publish", null, s.access()).andExpect(status().isOk());
        }
        return id;
    }

    // ---------- search ----------

    @Test
    void searchAndStatsNeedASession() throws Exception {
        api.get("/api/v1/search?q=anything").andExpect(status().isUnauthorized());
        api.get("/api/v1/stats").andExpect(status().isUnauthorized());
    }

    @Test
    void aQueryMustBeSensible() throws Exception {
        api.get("/api/v1/search", ada.access()).andExpect(status().isBadRequest());
        api.get("/api/v1/search?q=", ada.access()).andExpect(status().isBadRequest());
        api.get("/api/v1/search?q= a ", ada.access()).andExpect(status().isBadRequest());
        api.get("/api/v1/search?q=" + "x".repeat(101), ada.access()).andExpect(status().isBadRequest());
        api.get("/api/v1/search?q=ok&module=NOPE", ada.access()).andExpect(status().isBadRequest());
        api.get("/api/v1/search?q=ok", ada.access()).andExpect(status().isOk());
    }

    @Test
    void itFindsWhatIsOwnedInEveryModule() throws Exception {
        article(ada, "Zebra crossing", "About stripes", true);
        article(ada, "Draft thoughts", "A zebra in the body of a draft", false);
        create(ada, "/api/v1/posts", body("kind", "JOURNAL", "title", "Dear diary", "content", "I saw a zebra today"));
        String book = create(ada, "/api/v1/books", body("title", "Stripes and Hooves", "author", "Zebra Expert")).get("id").asText();
        create(ada, "/api/v1/books/" + book + "/notes", body("type", "NOTE", "content", "The zebra chapter is long"));
        create(ada, "/api/v1/books/" + book + "/notes", body("type", "QUOTE", "content", "Never trust a zebra"));
        create(ada, "/api/v1/reading-links", body("url", "https://example.com/zebra", "title", "Zebra facts"));
        create(ada, "/api/v1/projects", body("title", "Build a fence", "description", "Painted like a zebra"));
        create(ada, "/api/v1/experiences", body("title", "Safari", "location", "Zebra Plains"));
        create(ada, "/api/v1/goals", body("title", "Draw a zebra", "description", "Every week"));
        create(ada, "/api/v1/journal", body("kind", "REFLECTION", "content", "Thinking about zebra stripes"));

        JsonNode all = search(ada, "zebra");
        assertThat(kinds(all)).containsExactlyInAnyOrder("ARTICLE", "ARTICLE", "JOURNAL_ENTRY", "BOOK", "NOTE", "QUOTE", "LINK", "PROJECT",
                "EXPERIENCE", "GOAL", "GROW_ENTRY");
        assertThat(all.get("totalItems").asLong()).isEqualTo(11);

        JsonNode read = search(ada, "zebra").get("items");
        for (JsonNode hit : read) {
            String shown = hit.get("title").asText() + " " + (hit.has("snippet") ? hit.get("snippet").asText() : "");
            assertThat(shown.toLowerCase()).as(hit.toString()).contains("zebra");
            assertThat(hit.has("module")).isTrue();
        }

        // only one module
        JsonNode grow = read(ada, "/api/v1/search?q=zebra&module=GROW");
        assertThat(kinds(grow)).containsExactlyInAnyOrder("GOAL", "GROW_ENTRY");
        JsonNode write = read(ada, "/api/v1/search?q=zebra&module=WRITE");
        assertThat(kinds(write)).containsExactlyInAnyOrder("ARTICLE", "ARTICLE", "JOURNAL_ENTRY");

        // a note and a quote are opened on their book
        for (JsonNode hit : read) {
            String kind = hit.get("kind").asText();
            if (kind.equals("NOTE") || kind.equals("QUOTE")) {
                assertThat(hit.get("parentId").asText()).isEqualTo(book);
                assertThat(hit.get("title").asText()).endsWith("Stripes and Hooves");
            } else {
                assertThat(hit.has("parentId")).isFalse();
            }
        }
    }

    @Test
    void everyWordMustMatchInAnyOrderAndCaseDoesNotMatter() throws Exception {
        create(ada, "/api/v1/experiences", body("title", "Lisbon trip", "description", "Pastel de nata every morning"));
        create(ada, "/api/v1/experiences", body("title", "Porto trip", "description", "Wine cellars"));
        create(ada, "/api/v1/experiences", body("title", "Lisbon again", "description", "Trams"));

        assertThat(titles(search(ada, "lisbon trip"))).containsExactly("Lisbon trip");
        assertThat(titles(search(ada, "TRIP lisbon"))).containsExactly("Lisbon trip");
        assertThat(titles(search(ada, "lisbon nata"))).containsExactly("Lisbon trip");
        assertThat(titles(search(ada, "lisbon wine"))).isEmpty();
        assertThat(search(ada, "trip").get("totalItems").asLong()).isEqualTo(2);
    }

    @Test
    void aTitleMatchOutranksABodyMatchEvenWhenOlder() throws Exception {
        String body = article(ada, "Notes", "mentions the compiler in passing", false);
        String title = article(ada, "The compiler", "unrelated words", false);
        jdbc.update("update posts set updated_at = now() - interval '30 days' where id = ?::uuid", title);
        assertThat(body).isNotBlank();

        JsonNode hits = search(ada, "compiler");
        assertThat(titles(hits)).containsExactly("The compiler", "Notes");
        assertThat(hits.get("items").get(0).get("titleMatch").asBoolean()).isTrue();
        assertThat(hits.get("items").get(1).get("titleMatch").asBoolean()).isFalse();
    }

    @Test
    void itOnlyEverLooksAtTheCallersOwnThings() throws Exception {
        article(bob, "Public zebra article", "Published for everyone", true);
        create(bob, "/api/v1/goals", body("title", "Bob's secret zebra goal"));
        create(bob, "/api/v1/posts", body("kind", "JOURNAL", "title", "Bob's diary", "content", "zebra zebra"));
        assertThat(search(ada, "zebra").get("items")).isEmpty();
        assertThat(search(bob, "zebra").get("totalItems").asLong()).isEqualTo(3);
    }

    @Test
    void wildcardsAreOrdinaryCharacters() throws Exception {
        create(ada, "/api/v1/goals", body("title", "Save 100% of it"));
        create(ada, "/api/v1/goals", body("title", "Read a book"));
        create(ada, "/api/v1/goals", body("title", "snake_case names"));
        assertThat(titles(search(ada, "100%"))).containsExactly("Save 100% of it");
        assertThat(titles(search(ada, "%%"))).isEmpty();
        assertThat(titles(search(ada, "e_c"))).containsExactly("snake_case names");
        assertThat(titles(search(ada, "__"))).isEmpty();
        assertThat(titles(search(ada, "\\\\"))).isEmpty();
    }

    @Test
    void resultsArePagedAndASnippetIsCutAroundTheMatch() throws Exception {
        for (int i = 0; i < 25; i++) {
            create(ada, "/api/v1/goals", body("title", "Goal " + i + " about gardening"));
        }
        JsonNode first = read(ada, "/api/v1/search?q=gardening&size=10");
        assertThat(first.get("items")).hasSize(10);
        assertThat(first.get("totalItems").asLong()).isEqualTo(25);
        assertThat(first.get("totalPages").asLong()).isEqualTo(3);
        assertThat(read(ada, "/api/v1/search?q=gardening&size=10&page=2").get("items")).hasSize(5);
        assertThat(read(ada, "/api/v1/search?q=gardening&size=10&page=9").get("items")).isEmpty();
        assertThat(read(ada, "/api/v1/search?q=gardening&size=500").get("items")).hasSize(25); // size is capped at 50

        String long_ = "word ".repeat(200) + "needle " + "more ".repeat(200);
        create(ada, "/api/v1/goals", body("title", "Long one", "description", long_));
        JsonNode hit = search(ada, "needle").get("items").get(0);
        String snippet = hit.get("snippet").asText();
        assertThat(snippet).contains("needle").startsWith("…").endsWith("…");
        assertThat(snippet.length()).isLessThanOrEqualTo(170);
    }

    // ---------- statistics ----------

    @Test
    void aNewcomerHasZeroesInEverySection() throws Exception {
        JsonNode stats = read(ada, "/api/v1/stats");
        List<String> areas = new ArrayList<>();
        stats.get("sections").forEach(s -> areas.add(s.get("area").asText()));
        assertThat(areas).containsExactly("WRITE", "READ", "CREATE", "EXPLORE", "GROW", "INSPIRE");
        for (JsonNode section : stats.get("sections")) {
            assertThat(section.get("stats")).isNotEmpty();
            for (JsonNode stat : section.get("stats")) {
                assertThat(stat.get("value").asDouble()).as(stat.toString()).isZero();
            }
        }
    }

    @Test
    void statisticsAreTheCallersOwn() throws Exception {
        article(ada, "One", "two three four five", true);
        article(ada, "Draft", "", false);
        create(ada, "/api/v1/posts", body("kind", "JOURNAL", "title", "Diary", "content", "private words"));
        String book = create(ada, "/api/v1/books", body("title", "Done", "status", "COMPLETED", "totalPages", 200, "rating", 4)).get("id").asText();
        create(ada, "/api/v1/books/" + book + "/notes", body("type", "QUOTE", "content", "q"));
        create(ada, "/api/v1/goals", body("title", "A goal"));
        create(ada, "/api/v1/journal", body("kind", "GRATITUDE", "content", "thanks"));
        article(bob, "Bob's", "words", true);

        JsonNode stats = read(ada, "/api/v1/stats");
        assertThat(stat(stats, "WRITE", "published")).isEqualTo(1);
        assertThat(stat(stats, "WRITE", "unpublished")).isEqualTo(1);
        assertThat(stat(stats, "WRITE", "journal")).isEqualTo(1);
        assertThat(stat(stats, "WRITE", "words")).isGreaterThanOrEqualTo(4);
        assertThat(stat(stats, "READ", "completed")).isEqualTo(1);
        assertThat(stat(stats, "READ", "quotes")).isEqualTo(1);
        assertThat(stat(stats, "READ", "rating")).isEqualTo(4.0);
        assertThat(stat(stats, "GROW", "activeGoals")).isEqualTo(1);
        assertThat(stat(stats, "GROW", "entries")).isEqualTo(1);
        assertThat(stat(read(bob, "/api/v1/stats"), "WRITE", "published")).isEqualTo(1);
        assertThat(stat(read(bob, "/api/v1/stats"), "READ", "completed")).isZero();
    }

    private double stat(JsonNode stats, String area, String key) {
        for (JsonNode s : stats.get("sections")) {
            if (s.get("area").asText().equals(area)) {
                for (JsonNode st : s.get("stats")) {
                    if (st.get("key").asText().equals(key)) {
                        return st.get("value").asDouble();
                    }
                }
            }
        }
        throw new AssertionError("No stat " + area + "/" + key);
    }
}
