package com.lifelab.journey;

import static com.lifelab.support.AuthTestSupport.PASSWORD;
import static com.lifelab.support.AuthTestSupport.uniqueEmail;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lifelab.support.AbstractIntegrationTest;
import com.lifelab.support.AuthTestSupport;
import com.lifelab.support.AuthTestSupport.Session;
import com.lifelab.support.CapturingEmailService;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;

class JourneyApiTest extends AbstractIntegrationTest {

    @Autowired
    CapturingEmailService emails;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    Clock clock;

    final ObjectMapper json = new ObjectMapper();
    AuthTestSupport api;
    Session ada;
    Session bob;
    LocalDate today;

    @BeforeEach
    void setUp() throws Exception {
        api = new AuthTestSupport(mockMvc);
        ada = api.signUp(emails, uniqueEmail(), "Ada Lovelace");
        bob = api.signUp(emails, uniqueEmail(), "Bob Builder");
        today = LocalDate.now(clock);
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

    JsonNode create(Session s, String path, Map<String, Object> b) throws Exception {
        return parse(api.post(path, b, s.access()).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }

    JsonNode read(Session s, String path) throws Exception {
        return parse(api.get(path, s.access()).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    JsonNode put(Session s, String path, Map<String, Object> b) throws Exception {
        return parse(api.json(HttpMethod.PUT, path, b, s.access()).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    JsonNode moment(Session s, String title, LocalDate date, Object... kv) throws Exception {
        Map<String, Object> b = body("title", title, "date", date.toString());
        b.putAll(body(kv));
        return create(s, "/api/v1/journey/moments", b);
    }

    JsonNode timeline(Session s, String query) throws Exception {
        return read(s, "/api/v1/journey" + query);
    }

    List<String> titles(JsonNode page) {
        List<String> out = new ArrayList<>();
        page.get("items").forEach(i -> out.add(i.get("title").asText()));
        return out;
    }

    List<String> kinds(JsonNode page) {
        List<String> out = new ArrayList<>();
        page.get("items").forEach(i -> out.add(i.get("kind").asText()));
        return out;
    }

    /** One finished thing in every module, plus things that must not be on the timeline. */
    void everyModule(Session s) throws Exception {
        JsonNode article = create(s, "/api/v1/posts", body("kind", "ARTICLE", "title", "On engines", "content", "Words about engines."));
        api.post("/api/v1/posts/" + article.get("id").asText() + "/publish", null, s.access()).andExpect(status().isOk());
        create(s, "/api/v1/posts", body("kind", "ARTICLE", "title", "Only a draft", "content", "Not yet"));
        JsonNode journalPost = create(s, "/api/v1/posts", body("kind", "JOURNAL", "title", "Dear diary", "content", "Secret"));
        assertThat(journalPost.get("kind").asText()).isEqualTo("JOURNAL");

        create(s, "/api/v1/books", body("title", "Finished Book", "author", "Jane Author", "totalPages", 200, "status", "COMPLETED"));
        create(s, "/api/v1/books", body("title", "Still Reading", "totalPages", 200, "status", "READING"));

        JsonNode project = create(s, "/api/v1/projects", body("title", "Birdhouse"));
        put(s, "/api/v1/projects/" + project.get("id").asText() + "/status", body("status", "COMPLETED"));
        create(s, "/api/v1/projects", body("title", "Only planned"));

        create(s, "/api/v1/experiences", body("title", "Lisbon trip", "status", "DONE", "location", "Lisbon", "startDate", "2025-07-01", "endDate", "2025-07-05"));
        create(s, "/api/v1/experiences", body("title", "Wished for", "status", "WISHLIST"));

        JsonNode goal = create(s, "/api/v1/goals", body("title", "Run a 10k"));
        put(s, "/api/v1/goals/" + goal.get("id").asText() + "/status", body("status", "ACHIEVED"));
        create(s, "/api/v1/goals", body("title", "Still in focus"));
        JsonNode paused = create(s, "/api/v1/goals", body("title", "On pause"));
        put(s, "/api/v1/goals/" + paused.get("id").asText() + "/status", body("status", "PAUSED"));

        create(s, "/api/v1/journal", body("kind", "ACHIEVEMENT", "title", "Cooked for friends", "content", "Four courses, no disasters"));
        create(s, "/api/v1/journal", body("kind", "REFLECTION", "content", "A private thought"));
        create(s, "/api/v1/journal", body("kind", "GRATITUDE", "content", "Grateful for tea"));
    }

    // ---------- tests ----------

    @Test
    void everythingNeedsASession() throws Exception {
        api.get("/api/v1/journey").andExpect(status().isUnauthorized());
        api.get("/api/v1/journey/recap").andExpect(status().isUnauthorized());
        api.post("/api/v1/journey/moments", body("title", "x", "date", today.toString())).andExpect(status().isUnauthorized());
    }

    @Test
    void anEmptyLifeHasAnEmptyTimelineAndRecap() throws Exception {
        JsonNode t = timeline(ada, "");
        assertThat(t.get("items")).isEmpty();
        assertThat(t.get("totalItems").asLong()).isZero();
        assertThat(t.get("last").asBoolean()).isTrue();

        JsonNode r = read(ada, "/api/v1/journey/recap");
        assertThat(r.get("year").asInt()).isEqualTo(today.getYear());
        assertThat(r.has("month")).isFalse();
        assertThat(r.get("total").asLong()).isZero();
        assertThat(r.get("activeDays").asInt()).isZero();
        assertThat(r.get("months")).hasSize(12);
        assertThat(r.get("highlights")).isEmpty();
        assertThat(r.get("byKind")).hasSize(7);
    }

    // ---------- own moments ----------

    @Test
    void aPersonCanWriteEditAndRemoveTheirOwnMoments() throws Exception {
        JsonNode m = moment(ada, "  Moved to Lisbon  ", LocalDate.of(2024, 3, 1), "note", "  New city, new start  ");
        assertThat(m.get("kind").asText()).isEqualTo("LIFE_MOMENT");
        assertThat(m.get("module").asText()).isEqualTo("JOURNEY");
        assertThat(m.get("title").asText()).isEqualTo("Moved to Lisbon");
        assertThat(m.get("detail").asText()).isEqualTo("New city, new start");
        assertThat(m.get("version").asLong()).isZero();

        JsonNode t = timeline(ada, "");
        assertThat(titles(t)).containsExactly("Moved to Lisbon");
        assertThat(t.get("items").get(0).get("id").asText()).isEqualTo(m.get("id").asText());
        assertThat(t.get("items").get(0).get("version").asLong()).isZero();

        JsonNode edited = put(ada, "/api/v1/journey/moments/" + m.get("id").asText(),
                body("title", "Moved to Porto", "date", "2024-03-02", "version", m.get("version").asLong()));
        assertThat(edited.get("title").asText()).isEqualTo("Moved to Porto");
        assertThat(edited.get("date").asText()).isEqualTo("2024-03-02");
        assertThat(edited.has("detail")).isFalse(); // a full replacement: the absent note is cleared
        assertThat(edited.get("version").asLong()).isEqualTo(1);

        api.json(HttpMethod.DELETE, "/api/v1/journey/moments/" + m.get("id").asText(), null, ada.access()).andExpect(status().isNoContent());
        assertThat(timeline(ada, "").get("items")).isEmpty();
    }

    @Test
    void momentValidationAndConcurrency() throws Exception {
        api.post("/api/v1/journey/moments", body("title", "  ", "date", today.toString()), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/journey/moments", body("date", today.toString()), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/journey/moments", body("title", "No date"), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/journey/moments", body("title", "x".repeat(201), "date", today.toString()), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/journey/moments", body("title", "x", "note", "n".repeat(2001), "date", today.toString()), ada.access())
                .andExpect(status().isBadRequest());
        api.post("/api/v1/journey/moments", body("title", "Future", "date", today.plusDays(5).toString()), ada.access())
                .andExpect(status().isUnprocessableEntity());
        moment(ada, "Tomorrow somewhere on Earth", today.plusDays(1));

        JsonNode m = moment(ada, "Original", LocalDate.of(2024, 1, 1));
        String url = "/api/v1/journey/moments/" + m.get("id").asText();
        api.json(HttpMethod.PUT, url, body("title", "No version", "date", "2024-01-01"), ada.access()).andExpect(status().isBadRequest());
        api.json(HttpMethod.PUT, url, body("title", "Future", "date", today.plusDays(9).toString(), "version", 0), ada.access())
                .andExpect(status().isUnprocessableEntity());
        put(ada, url, body("title", "First edit", "date", "2024-01-01", "version", 0));
        api.json(HttpMethod.PUT, url, body("title", "Stale", "date", "2024-01-01", "version", 0), ada.access())
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    void nobodyElseCanTouchMyMoments() throws Exception {
        JsonNode m = moment(ada, "Mine", LocalDate.of(2024, 1, 1));
        String url = "/api/v1/journey/moments/" + m.get("id").asText();
        api.json(HttpMethod.PUT, url, body("title", "Stolen", "date", "2024-01-01", "version", 0), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, url, null, bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, "/api/v1/journey/moments/" + UUID.randomUUID(), null, ada.access()).andExpect(status().isNotFound());
        assertThat(titles(timeline(bob, "")))
                .isEmpty();
        assertThat(titles(timeline(ada, ""))).containsExactly("Mine");
    }

    // ---------- the timeline ----------

    @Test
    void theTimelineMergesTheMilestonesOfEveryModuleAndNothingElse() throws Exception {
        everyModule(ada);
        moment(ada, "Got married", LocalDate.of(2023, 6, 10));

        JsonNode t = timeline(ada, "?size=50");
        assertThat(titles(t)).containsExactlyInAnyOrder("On engines", "Finished Book", "Birdhouse", "Lisbon trip", "Run a 10k",
                "Cooked for friends", "Got married");
        assertThat(kinds(t)).containsExactlyInAnyOrder("ARTICLE_PUBLISHED", "BOOK_FINISHED", "PROJECT_COMPLETED", "EXPERIENCE_VISITED",
                "GOAL_ACHIEVED", "WIN_NOTED", "LIFE_MOMENT");
        assertThat(t.get("totalItems").asLong()).isEqualTo(7);

        // newest first
        List<String> dates = new ArrayList<>();
        t.get("items").forEach(i -> dates.add(i.get("date").asText()));
        assertThat(dates).isSortedAccordingTo(java.util.Comparator.reverseOrder());
        assertThat(dates.get(dates.size() - 1)).isEqualTo("2023-06-10");

        JsonNode lisbon = find(t, "EXPERIENCE_VISITED");
        assertThat(lisbon.get("module").asText()).isEqualTo("EXPLORE");
        assertThat(lisbon.get("date").asText()).isEqualTo("2025-07-05"); // the end of the trip
        assertThat(lisbon.get("detail").asText()).isEqualTo("Lisbon");
        assertThat(find(t, "BOOK_FINISHED").get("detail").asText()).isEqualTo("by Jane Author");
        assertThat(find(t, "BOOK_FINISHED").get("date").asText()).isEqualTo(today.toString());
        JsonNode win = find(t, "WIN_NOTED");
        assertThat(win.get("detail").asText()).isEqualTo("Four courses, no disasters");
        assertThat(find(t, "GOAL_ACHIEVED").get("module").asText()).isEqualTo("GROW");
    }

    JsonNode find(JsonNode page, String kind) {
        for (JsonNode i : page.get("items")) {
            if (i.get("kind").asText().equals(kind)) {
                return i;
            }
        }
        throw new AssertionError("no " + kind + " on the timeline");
    }

    @Test
    void aWinWithoutATitleIsShownByItsText() throws Exception {
        create(ada, "/api/v1/journal", body("kind", "ACHIEVEMENT", "content", "Finally   fixed\nthe bike"));
        JsonNode win = find(timeline(ada, ""), "WIN_NOTED");
        assertThat(win.get("title").asText()).isEqualTo("Finally fixed the bike");
        assertThat(win.has("detail")).isFalse();
    }

    @Test
    void whatIsNoLongerAMilestoneLeavesTheTimeline() throws Exception {
        JsonNode article = create(ada, "/api/v1/posts", body("kind", "ARTICLE", "title", "Soon unpublished", "content", "x"));
        api.post("/api/v1/posts/" + article.get("id").asText() + "/publish", null, ada.access()).andExpect(status().isOk());
        JsonNode book = create(ada, "/api/v1/books", body("title", "Read then reread", "totalPages", 100, "status", "COMPLETED"));
        JsonNode goal = create(ada, "/api/v1/goals", body("title", "Then let go"));
        put(ada, "/api/v1/goals/" + goal.get("id").asText() + "/status", body("status", "ACHIEVED"));
        assertThat(timeline(ada, "").get("totalItems").asLong()).isEqualTo(3);

        api.post("/api/v1/posts/" + article.get("id").asText() + "/unpublish", null, ada.access()).andExpect(status().isOk());
        put(ada, "/api/v1/books/" + book.get("id").asText() + "/progress", body("currentPage", 40));
        put(ada, "/api/v1/goals/" + goal.get("id").asText() + "/status", body("status", "ACTIVE"));
        assertThat(timeline(ada, "").get("items")).isEmpty();

        // deleting the thing itself leaves no trace either
        put(ada, "/api/v1/goals/" + goal.get("id").asText() + "/status", body("status", "ACHIEVED"));
        assertThat(timeline(ada, "").get("totalItems").asLong()).isEqualTo(1);
        api.json(HttpMethod.DELETE, "/api/v1/goals/" + goal.get("id").asText(), null, ada.access()).andExpect(status().isNoContent());
        assertThat(timeline(ada, "").get("items")).isEmpty();
    }

    @Test
    void theTimelineIsPrivateToItsOwner() throws Exception {
        everyModule(ada);
        moment(ada, "Mine alone", LocalDate.of(2024, 1, 1));
        assertThat(timeline(bob, "").get("items")).isEmpty();
        assertThat(read(bob, "/api/v1/journey/recap?year=2025").get("total").asLong()).isZero();
        assertThat(timeline(ada, "").get("totalItems").asLong()).isEqualTo(7);
    }

    @Test
    void filtersByModuleAndByDates() throws Exception {
        everyModule(ada);
        moment(ada, "Got married", LocalDate.of(2023, 6, 10));
        moment(ada, "Changed jobs", LocalDate.of(2023, 9, 1));

        assertThat(titles(timeline(ada, "?module=GROW&size=50"))).containsExactlyInAnyOrder("Run a 10k", "Cooked for friends");
        assertThat(titles(timeline(ada, "?module=JOURNEY"))).containsExactly("Changed jobs", "Got married");
        assertThat(titles(timeline(ada, "?module=EXPLORE"))).containsExactly("Lisbon trip");

        assertThat(titles(timeline(ada, "?from=2023-01-01&to=2023-12-31"))).containsExactly("Changed jobs", "Got married");
        assertThat(titles(timeline(ada, "?from=2023-06-10&to=2023-06-10"))).containsExactly("Got married"); // inclusive
        assertThat(titles(timeline(ada, "?from=2025-07-01&to=2025-07-31"))).containsExactly("Lisbon trip");
        assertThat(timeline(ada, "?from=2023-01-01&to=2023-12-31&module=READ").get("items")).isEmpty();

        api.get("/api/v1/journey?from=2024-02-01&to=2024-01-01", ada.access()).andExpect(status().isBadRequest());
        api.get("/api/v1/journey?module=NOPE", ada.access()).andExpect(status().isBadRequest());
    }

    @Test
    void pagesMergeTheModulesInOrderWithoutGapsOrRepeats() throws Exception {
        for (int i = 1; i <= 7; i++) {
            moment(ada, "Own " + i, today.minusDays(2L * i));
        }
        for (int i = 1; i <= 6; i++) {
            create(ada, "/api/v1/journal", body("kind", "ACHIEVEMENT", "title", "Win " + i, "content", "c", "entryDate", today.minusDays(2L * i - 1).toString()));
        }
        // days alternate: win 1 (-1), own 1 (-2), win 2 (-3), own 2 (-4)...

        List<String> seen = new ArrayList<>();
        for (int page = 0; page < 3; page++) {
            JsonNode t = timeline(ada, "?size=5&page=" + page);
            assertThat(t.get("totalItems").asLong()).isEqualTo(13);
            assertThat(t.get("totalPages").asInt()).isEqualTo(3);
            assertThat(t.get("last").asBoolean()).isEqualTo(page == 2);
            seen.addAll(titles(t));
        }
        assertThat(seen).hasSize(13).doesNotHaveDuplicates();
        assertThat(seen.subList(0, 4)).containsExactly("Win 1", "Own 1", "Win 2", "Own 2");
        assertThat(seen.get(12)).isEqualTo("Own 7");
        assertThat(timeline(ada, "?size=5&page=3").get("items")).isEmpty();
    }

    @Test
    void thePageWindowIsBounded() throws Exception {
        api.get("/api/v1/journey?size=50&page=40", ada.access()).andExpect(status().isBadRequest());
        api.get("/api/v1/journey?size=50&page=39", ada.access()).andExpect(status().isOk());
        assertThat(timeline(ada, "?size=500").get("size").asInt()).isEqualTo(50);
        assertThat(timeline(ada, "?size=0").get("size").asInt()).isEqualTo(1);
    }

    // ---------- recap ----------

    @Test
    void aYearRecapCountsEachKindAndEachMonth() throws Exception {
        moment(ada, "Got married", LocalDate.of(2023, 6, 10));
        moment(ada, "Changed jobs", LocalDate.of(2023, 9, 1));
        moment(ada, "Another day", LocalDate.of(2023, 9, 1));
        create(ada, "/api/v1/experiences", body("title", "Rome", "status", "DONE", "startDate", "2023-09-20", "endDate", "2023-09-25"));
        create(ada, "/api/v1/experiences", body("title", "Oslo", "status", "DONE", "startDate", "2022-12-30"));

        JsonNode r = read(ada, "/api/v1/journey/recap?year=2023");
        assertThat(r.get("year").asInt()).isEqualTo(2023);
        assertThat(r.get("from").asText()).isEqualTo("2023-01-01");
        assertThat(r.get("to").asText()).isEqualTo("2023-12-31");
        assertThat(r.get("total").asLong()).isEqualTo(4);
        assertThat(r.get("activeDays").asInt()).isEqualTo(3);
        assertThat(count(r, "LIFE_MOMENT")).isEqualTo(3);
        assertThat(count(r, "EXPERIENCE_VISITED")).isEqualTo(1);
        assertThat(count(r, "BOOK_FINISHED")).isZero();
        assertThat(r.get("months").get(5).get("month").asText()).isEqualTo("2023-06");
        assertThat(r.get("months").get(5).get("count").asLong()).isEqualTo(1);
        assertThat(r.get("months").get(8).get("count").asLong()).isEqualTo(3);
        assertThat(r.get("months").get(0).get("count").asLong()).isZero();
        assertThat(r.get("highlights")).hasSize(4);
    }

    long count(JsonNode recap, String kind) {
        for (JsonNode k : recap.get("byKind")) {
            if (k.get("kind").asText().equals(kind)) {
                return k.get("count").asLong();
            }
        }
        throw new AssertionError(kind);
    }

    @Test
    void aMonthRecapIsAboutThatMonthButShowsTheWholeYear() throws Exception {
        moment(ada, "Got married", LocalDate.of(2023, 6, 10));
        moment(ada, "Changed jobs", LocalDate.of(2023, 9, 1));
        moment(ada, "End of month", LocalDate.of(2023, 9, 30));
        moment(ada, "Next month", LocalDate.of(2023, 10, 1));

        JsonNode r = read(ada, "/api/v1/journey/recap?year=2023&month=9");
        assertThat(r.get("month").asInt()).isEqualTo(9);
        assertThat(r.get("from").asText()).isEqualTo("2023-09-01");
        assertThat(r.get("to").asText()).isEqualTo("2023-09-30");
        assertThat(r.get("total").asLong()).isEqualTo(2);
        assertThat(r.get("activeDays").asInt()).isEqualTo(2);
        assertThat(titles(r.get("highlights").isArray() ? wrap(r.get("highlights")) : r)).containsExactly("End of month", "Changed jobs");
        assertThat(r.get("months")).hasSize(12);
        assertThat(r.get("months").get(5).get("count").asLong()).isEqualTo(1); // June still shows

        JsonNode feb = read(ada, "/api/v1/journey/recap?year=2024&month=2"); // a leap year
        assertThat(feb.get("to").asText()).isEqualTo("2024-02-29");
        assertThat(feb.get("total").asLong()).isZero();
    }

    JsonNode wrap(JsonNode items) {
        return json.createObjectNode().set("items", items);
    }

    @Test
    void recapHighlightsPreferTheBigMilestones() throws Exception {
        everyModule(ada);
        for (int i = 1; i <= 8; i++) {
            create(ada, "/api/v1/journal", body("kind", "ACHIEVEMENT", "title", "Small win " + i, "content", "c"));
        }
        JsonNode r = read(ada, "/api/v1/journey/recap");
        assertThat(r.get("highlights")).hasSize(6);
        List<String> kinds = new ArrayList<>();
        r.get("highlights").forEach(h -> kinds.add(h.get("kind").asText()));
        // today's milestones: goal, project, book, article, then small wins fill what is left (the trip was last year)
        assertThat(kinds).contains("GOAL_ACHIEVED", "PROJECT_COMPLETED", "BOOK_FINISHED", "ARTICLE_PUBLISHED");
        assertThat(r.get("total").asLong()).isGreaterThanOrEqualTo(12);
    }

    @Test
    void recapRejectsImpossiblePeriods() throws Exception {
        api.get("/api/v1/journey/recap?month=13", ada.access()).andExpect(status().isBadRequest());
        api.get("/api/v1/journey/recap?month=0", ada.access()).andExpect(status().isBadRequest());
        api.get("/api/v1/journey/recap?year=1800", ada.access()).andExpect(status().isBadRequest());
        api.get("/api/v1/journey/recap?year=abc", ada.access()).andExpect(status().isBadRequest());
    }

    // ---------- database and account ----------

    @Test
    void theDatabaseRefusesABlankTitle() {
        UUID owner = jdbc.queryForObject("select id from users limit 1", UUID.class);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> jdbc.update(
                "insert into life_moments (id, owner_id, title, moment_date) values (?, ?, '   ', current_date)", UUID.randomUUID(), owner))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }

    @Test
    void deletingAnAccountRemovesItsMoments() throws Exception {
        String email = uniqueEmail();
        Session doomed = api.signUp(emails, email, "Doomed");
        UUID userId = jdbc.queryForObject("select id from users where email = ?", UUID.class, email);
        moment(doomed, "Private moment", LocalDate.of(2024, 1, 1));
        moment(ada, "Survivor", LocalDate.of(2024, 1, 1));

        api.json(HttpMethod.DELETE, "/api/v1/users/me", Map.of("password", PASSWORD), doomed.access()).andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("select count(*) from life_moments where owner_id = ?", Integer.class, userId)).isZero();
        assertThat(titles(timeline(ada, ""))).containsExactly("Survivor");
    }
}
