package com.lifelab.inspire;

import static com.lifelab.support.AuthTestSupport.uniqueEmail;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lifelab.support.AbstractIntegrationTest;
import com.lifelab.support.AuthTestSupport;
import com.lifelab.support.AuthTestSupport.Session;
import com.lifelab.support.CapturingEmailService;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.ResultActions;

class InspireApiTest extends AbstractIntegrationTest {

    @Autowired
    CapturingEmailService emails;

    final ObjectMapper json = new ObjectMapper();
    AuthTestSupport api;
    Session ada;
    Session bob;
    final LocalDate today = LocalDate.now();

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

    JsonNode parse(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    JsonNode read(Session s, String path) throws Exception {
        return parse(api.get(path, s.access()).andExpect(status().isOk()));
    }

    JsonNode idea(Session s, Object... kv) throws Exception {
        return parse(api.post("/api/v1/ideas", body(kv), s.access()).andExpect(status().isCreated()));
    }

    JsonNode put(Session s, String path, Map<String, Object> b) throws Exception {
        return parse(api.json(HttpMethod.PUT, path, b, s.access()).andExpect(status().isOk()));
    }

    JsonNode challenge(Session s, Object... kv) throws Exception {
        return parse(api.post("/api/v1/challenges", body(kv), s.access()).andExpect(status().isCreated()));
    }

    JsonNode custom(Session s, String title, int days, LocalDate start) throws Exception {
        return challenge(s, "title", title, "totalDays", days, "startDate", start.toString(), "today", today.toString());
    }

    JsonNode tick(Session s, String id, int day) throws Exception {
        return put(s, "/api/v1/challenges/" + id + "/days/" + day, body("today", today.toString()));
    }

    List<String> titles(JsonNode page) {
        List<String> out = new ArrayList<>();
        page.get("items").forEach(i -> out.add(i.get("title").asText()));
        return out;
    }

    // ---------- ideas ----------

    @Test
    void everythingNeedsASession() throws Exception {
        api.get("/api/v1/ideas").andExpect(status().isUnauthorized());
        api.get("/api/v1/challenges").andExpect(status().isUnauthorized());
        api.get("/api/v1/challenges/catalog").andExpect(status().isUnauthorized());
    }

    @Test
    void anIdeaIsCreatedReadUpdatedAndDeleted() throws Exception {
        JsonNode created = idea(ada, "title", "  A story about a lighthouse  ", "note", "Told from the gull's side", "area", "WRITE");
        assertThat(created.get("title").asText()).isEqualTo("A story about a lighthouse");
        assertThat(created.get("status").asText()).isEqualTo("NEW");
        assertThat(created.get("pinned").asBoolean()).isFalse();
        String id = created.get("id").asText();

        JsonNode updated = put(ada, "/api/v1/ideas/" + id,
                body("title", "A lighthouse story", "note", "Gull's side, in letters", "area", "WRITE", "version", created.get("version").asLong()));
        assertThat(updated.get("title").asText()).isEqualTo("A lighthouse story");
        assertThat(updated.get("version").asLong()).isGreaterThan(created.get("version").asLong());

        assertThat(read(ada, "/api/v1/ideas/" + id).get("note").asText()).isEqualTo("Gull's side, in letters");
        api.json(HttpMethod.DELETE, "/api/v1/ideas/" + id, null, ada.access()).andExpect(status().isNoContent());
        api.get("/api/v1/ideas/" + id, ada.access()).andExpect(status().isNotFound());
    }

    @Test
    void anIdeaNeedsATitleAndAStaleUpdateConflicts() throws Exception {
        api.post("/api/v1/ideas", body("title", "   "), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/ideas", body("title", "x".repeat(201)), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/ideas", body("title", "ok", "note", "n".repeat(5001)), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/ideas", body("title", "ok", "area", "NOWHERE"), ada.access()).andExpect(status().isBadRequest());

        JsonNode created = idea(ada, "title", "Original");
        String id = created.get("id").asText();
        long v = created.get("version").asLong();
        api.json(HttpMethod.PUT, "/api/v1/ideas/" + id, body("title", "No version"), ada.access()).andExpect(status().isBadRequest());
        put(ada, "/api/v1/ideas/" + id, body("title", "First edit", "version", v));
        api.json(HttpMethod.PUT, "/api/v1/ideas/" + id, body("title", "Second edit", "version", v), ada.access()).andExpect(status().isConflict());
    }

    @Test
    void ideasMoveThroughTheirStatusAndPinToTheTop() throws Exception {
        String a = idea(ada, "title", "Alpha idea").get("id").asText();
        String b = idea(ada, "title", "Beta idea").get("id").asText();
        String c = idea(ada, "title", "Gamma idea").get("id").asText();

        assertThat(put(ada, "/api/v1/ideas/" + a + "/status", body("status", "EXPLORING")).get("status").asText()).isEqualTo("EXPLORING");
        assertThat(put(ada, "/api/v1/ideas/" + b + "/pin", body("pinned", true)).get("pinned").asBoolean()).isTrue();
        api.json(HttpMethod.PUT, "/api/v1/ideas/" + a + "/status", body("status", "WHATEVER"), ada.access()).andExpect(status().isBadRequest());

        // pinned first, then the most recently touched
        assertThat(titles(read(ada, "/api/v1/ideas"))).containsExactly("Beta idea", "Alpha idea", "Gamma idea");
        put(ada, "/api/v1/ideas/" + b + "/pin", body("pinned", false));
        assertThat(titles(read(ada, "/api/v1/ideas"))).containsExactly("Beta idea", "Alpha idea", "Gamma idea");
        assertThat(c).isNotBlank();

        assertThat(titles(read(ada, "/api/v1/ideas?status=EXPLORING"))).containsExactly("Alpha idea");
        assertThat(read(ada, "/api/v1/ideas?status=DONE").get("items")).isEmpty();
    }

    @Test
    void ideasCanBeFilteredByAreaAndSearchedAndWildcardsAreOrdinary() throws Exception {
        idea(ada, "title", "Paint the shed", "area", "CREATE", "note", "Blue, like the sea");
        idea(ada, "title", "Read about tides", "area", "READ");
        idea(ada, "title", "Reach 100% effort", "area", "GROW");
        idea(ada, "title", "snake_case names");

        assertThat(titles(read(ada, "/api/v1/ideas?area=CREATE"))).containsExactly("Paint the shed");
        assertThat(titles(read(ada, "/api/v1/ideas?q=SEA"))).containsExactly("Paint the shed");
        assertThat(titles(read(ada, "/api/v1/ideas?q=100%"))).containsExactly("Reach 100% effort");
        assertThat(titles(read(ada, "/api/v1/ideas?q=%"))).containsExactly("Reach 100% effort");
        assertThat(titles(read(ada, "/api/v1/ideas?q=e_c"))).containsExactly("snake_case names");
        assertThat(read(ada, "/api/v1/ideas?q=zzz").get("items")).isEmpty();
    }

    @Test
    void ideasArePaged() throws Exception {
        for (int i = 0; i < 12; i++) {
            idea(ada, "title", "Idea " + i);
        }
        JsonNode first = read(ada, "/api/v1/ideas?size=5");
        assertThat(first.get("items")).hasSize(5);
        assertThat(first.get("totalItems").asLong()).isEqualTo(12);
        assertThat(first.get("totalPages").asLong()).isEqualTo(3);
        assertThat(read(ada, "/api/v1/ideas?size=5&page=2").get("items")).hasSize(2);
    }

    @Test
    void ideasAreStrictlyPrivate() throws Exception {
        String id = idea(ada, "title", "Ada's secret plan", "note", "Tell nobody").get("id").asText();
        assertThat(read(bob, "/api/v1/ideas").get("items")).isEmpty();
        api.get("/api/v1/ideas/" + id, bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, "/api/v1/ideas/" + id, body("title", "Mine now", "version", 0), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, "/api/v1/ideas/" + id + "/status", body("status", "DONE"), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, "/api/v1/ideas/" + id + "/pin", body("pinned", true), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, "/api/v1/ideas/" + id, null, bob.access()).andExpect(status().isNotFound());
        assertThat(read(ada, "/api/v1/ideas/" + id).get("title").asText()).isEqualTo("Ada's secret plan");
        // and nothing is public
        api.get("/api/v1/ideas/" + id).andExpect(status().isUnauthorized());
    }

    // ---------- challenges ----------

    @Test
    void theCatalogueOffersReadyMadeChallengesWithAPromptForEachDay() throws Exception {
        JsonNode catalog = parse(api.get("/api/v1/challenges/catalog", ada.access()).andExpect(status().isOk()));
        assertThat(catalog.size()).isGreaterThanOrEqualTo(5);
        for (JsonNode entry : catalog) {
            assertThat(entry.get("key").asText()).isNotBlank();
            assertThat(entry.get("prompts")).hasSize(entry.get("totalDays").asInt());
        }
    }

    @Test
    void aCatalogueChallengeTakesItsDetailsFromTheCatalogue() throws Exception {
        JsonNode started = challenge(ada, "catalogKey", "write-7", "today", today.toString());
        assertThat(started.get("title").asText()).isEqualTo("A week of writing");
        assertThat(started.get("area").asText()).isEqualTo("WRITE");
        assertThat(started.get("totalDays").asInt()).isEqualTo(7);
        assertThat(started.get("status").asText()).isEqualTo("ACTIVE");
        assertThat(started.get("startDate").asText()).isEqualTo(today.toString());
        assertThat(started.get("todayNumber").asInt()).isEqualTo(1);
        assertThat(started.get("days")).hasSize(7);
        assertThat(started.get("days").get(0).get("prompt").asText()).isNotBlank();
        assertThat(started.get("days").get(0).get("unlocked").asBoolean()).isTrue();
        assertThat(started.get("days").get(1).get("unlocked").asBoolean()).isFalse();

        api.post("/api/v1/challenges", body("catalogKey", "nope"), ada.access()).andExpect(status().isBadRequest());
    }

    @Test
    void aCustomChallengeNeedsATitleAndALengthOfThreeToSixtyDays() throws Exception {
        api.post("/api/v1/challenges", body("totalDays", 7), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/challenges", body("title", "Sketch"), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/challenges", body("title", "Sketch", "totalDays", 2), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/challenges", body("title", "Sketch", "totalDays", 61), ada.access()).andExpect(status().isBadRequest());
        JsonNode ok = challenge(ada, "title", "Sketch daily", "totalDays", 30, "today", today.toString());
        assertThat(ok.get("days")).hasSize(30);
        assertThat(ok.get("days").get(0).get("prompt")).isNull();
        // a start date far away is refused
        api.post("/api/v1/challenges", body("title", "Far", "totalDays", 5, "startDate", today.plusDays(40).toString(), "today", today.toString()),
                ada.access()).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void aDayCanBeTickedOnceItHasComeAndATickIsIdempotent() throws Exception {
        String id = custom(ada, "Walk", 5, today.minusDays(1)).get("id").asText();

        JsonNode after = put(ada, "/api/v1/challenges/" + id + "/days/1", body("note", "Around the park", "today", today.toString()));
        assertThat(after.get("doneDays").asInt()).isEqualTo(1);
        assertThat(after.get("days").get(0).get("done").asBoolean()).isTrue();
        assertThat(after.get("days").get(0).get("note").asText()).isEqualTo("Around the park");
        assertThat(after.get("todayNumber").asInt()).isEqualTo(2);

        // again: still one day done, the note is replaced
        JsonNode again = put(ada, "/api/v1/challenges/" + id + "/days/1", body("note", "Longer walk", "today", today.toString()));
        assertThat(again.get("doneDays").asInt()).isEqualTo(1);
        assertThat(again.get("days").get(0).get("note").asText()).isEqualTo("Longer walk");

        // day 2 is today: allowed. Day 3 has not come yet.
        assertThat(tick(ada, id, 2).get("doneDays").asInt()).isEqualTo(2);
        api.json(HttpMethod.PUT, "/api/v1/challenges/" + id + "/days/3", body("today", today.toString()), ada.access())
                .andExpect(status().isUnprocessableEntity());
        // a day outside the challenge does not exist
        api.json(HttpMethod.PUT, "/api/v1/challenges/" + id + "/days/6", body("today", today.toString()), ada.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, "/api/v1/challenges/" + id + "/days/0", body("today", today.toString()), ada.access()).andExpect(status().isNotFound());
    }

    @Test
    void aMissedDayCanBeCaughtUpAtAnyTime() throws Exception {
        String id = custom(ada, "Draw", 4, today.minusDays(3)).get("id").asText();
        JsonNode view = read(ada, "/api/v1/challenges/" + id + "?today=" + today);
        assertThat(view.get("todayNumber").asInt()).isEqualTo(4);
        assertThat(view.get("status").asText()).isEqualTo("ACTIVE");
        assertThat(tick(ada, id, 3).get("doneDays").asInt()).isEqualTo(1);
        assertThat(tick(ada, id, 1).get("doneDays").asInt()).isEqualTo(2);
    }

    @Test
    void doingEveryDayCompletesTheChallengeAndUndoingADayReopensIt() throws Exception {
        String id = custom(ada, "Three days", 3, today.minusDays(2)).get("id").asText();
        tick(ada, id, 1);
        tick(ada, id, 2);
        JsonNode done = tick(ada, id, 3);
        assertThat(done.get("status").asText()).isEqualTo("COMPLETED");
        assertThat(done.get("completedOn").asText()).isEqualTo(today.toString());
        assertThat(done.get("doneDays").asInt()).isEqualTo(3);

        JsonNode reopened = parse(api.json(HttpMethod.DELETE, "/api/v1/challenges/" + id + "/days/2?today=" + today, null, ada.access())
                .andExpect(status().isOk()));
        assertThat(reopened.get("status").asText()).isEqualTo("ACTIVE");
        assertThat(reopened.get("completedOn")).isNull();
        assertThat(reopened.get("doneDays").asInt()).isEqualTo(2);
        assertThat(reopened.get("days").get(1).get("done").asBoolean()).isFalse();

        // undoing a day that was never done changes nothing
        assertThat(parse(api.json(HttpMethod.DELETE, "/api/v1/challenges/" + id + "/days/2?today=" + today, null, ada.access())
                .andExpect(status().isOk())).get("doneDays").asInt()).isEqualTo(2);
    }

    @Test
    void aChallengeCanBeLetGoAndPickedUpAgain() throws Exception {
        String id = custom(ada, "Meditate", 5, today).get("id").asText();
        assertThat(put(ada, "/api/v1/challenges/" + id + "/status", body("status", "LET_GO", "today", today.toString())).get("status").asText())
                .isEqualTo("LET_GO");
        // nothing can be ticked while it is let go
        api.json(HttpMethod.PUT, "/api/v1/challenges/" + id + "/days/1", body("today", today.toString()), ada.access())
                .andExpect(status().isUnprocessableEntity());
        assertThat(put(ada, "/api/v1/challenges/" + id + "/status", body("status", "ACTIVE", "today", today.toString())).get("status").asText())
                .isEqualTo("ACTIVE");
        assertThat(tick(ada, id, 1).get("doneDays").asInt()).isEqualTo(1);
        // completing by choice is not possible
        api.json(HttpMethod.PUT, "/api/v1/challenges/" + id + "/status", body("status", "COMPLETED", "today", today.toString()), ada.access())
                .andExpect(status().isBadRequest());
    }

    @Test
    void atMostFiveChallengesCanBeActiveAtOnce() throws Exception {
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            ids.add(custom(ada, "Challenge " + i, 5, today).get("id").asText());
        }
        api.post("/api/v1/challenges", body("title", "One too many", "totalDays", 5, "today", today.toString()), ada.access())
                .andExpect(status().isUnprocessableEntity());
        // letting one go makes room; picking it up again does not fit while the room is taken
        put(ada, "/api/v1/challenges/" + ids.get(0) + "/status", body("status", "LET_GO", "today", today.toString()));
        String sixth = custom(ada, "Sixth", 5, today).get("id").asText();
        api.json(HttpMethod.PUT, "/api/v1/challenges/" + ids.get(0) + "/status", body("status", "ACTIVE", "today", today.toString()), ada.access())
                .andExpect(status().isUnprocessableEntity());
        assertThat(sixth).isNotBlank();
    }

    @Test
    void challengesAreListedWithTheirProgressAndFilteredByStatus() throws Exception {
        String a = custom(ada, "First", 3, today.minusDays(2)).get("id").asText();
        custom(ada, "Second", 4, today);
        tick(ada, a, 1);
        tick(ada, a, 2);

        JsonNode all = read(ada, "/api/v1/challenges");
        assertThat(all.get("totalItems").asLong()).isEqualTo(2);
        for (JsonNode c : all.get("items")) {
            if (c.get("title").asText().equals("First")) {
                assertThat(c.get("doneDays").asInt()).isEqualTo(2);
                assertThat(c.get("totalDays").asInt()).isEqualTo(3);
            } else {
                assertThat(c.get("doneDays").asInt()).isZero();
            }
        }
        tick(ada, a, 3);
        assertThat(titles(read(ada, "/api/v1/challenges?status=COMPLETED"))).containsExactly("First");
        assertThat(titles(read(ada, "/api/v1/challenges?status=ACTIVE"))).containsExactly("Second");
        api.get("/api/v1/challenges?status=BOGUS", ada.access()).andExpect(status().isBadRequest());
    }

    @Test
    void aDeletedChallengeTakesItsDaysWithIt() throws Exception {
        String id = custom(ada, "Temporary", 3, today).get("id").asText();
        tick(ada, id, 1);
        api.json(HttpMethod.DELETE, "/api/v1/challenges/" + id, null, ada.access()).andExpect(status().isNoContent());
        api.get("/api/v1/challenges/" + id, ada.access()).andExpect(status().isNotFound());
        assertThat(read(ada, "/api/v1/challenges").get("items")).isEmpty();
    }

    @Test
    void challengesAreStrictlyPrivate() throws Exception {
        String id = custom(ada, "Ada only", 5, today).get("id").asText();
        assertThat(read(bob, "/api/v1/challenges").get("items")).isEmpty();
        api.get("/api/v1/challenges/" + id, bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, "/api/v1/challenges/" + id + "/days/1", body("today", today.toString()), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, "/api/v1/challenges/" + id + "/days/1", null, bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, "/api/v1/challenges/" + id + "/status", body("status", "LET_GO"), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, "/api/v1/challenges/" + id, null, bob.access()).andExpect(status().isNotFound());
        assertThat(read(ada, "/api/v1/challenges/" + id).get("doneDays").asInt()).isZero();
    }

    // ---------- search and statistics ----------

    @Test
    void ideasAndChallengesAreFoundBySearchAndOnlyByTheirOwner() throws Exception {
        idea(ada, "title", "Build a heron hide", "note", "By the marsh");
        custom(ada, "Heron watching", 5, today);
        idea(bob, "title", "Bob's heron plan");

        JsonNode hits = read(ada, "/api/v1/search?q=heron&size=50");
        List<String> kinds = new ArrayList<>();
        hits.get("items").forEach(i -> {
            kinds.add(i.get("kind").asText());
            assertThat(i.get("module").asText()).isEqualTo("INSPIRE");
        });
        assertThat(kinds).containsExactlyInAnyOrder("IDEA", "CHALLENGE");
        assertThat(read(ada, "/api/v1/search?q=heron&module=INSPIRE").get("totalItems").asLong()).isEqualTo(2);
        assertThat(read(ada, "/api/v1/search?q=heron&module=WRITE").get("items")).isEmpty();
        assertThat(read(bob, "/api/v1/search?q=heron&size=50").get("totalItems").asLong()).isEqualTo(1);
    }

    @Test
    void statisticsCountIdeasAndChallenges() throws Exception {
        idea(ada, "title", "One");
        String two = idea(ada, "title", "Two").get("id").asText();
        put(ada, "/api/v1/ideas/" + two + "/status", body("status", "DONE"));
        String done = custom(ada, "Quick", 3, today.minusDays(2)).get("id").asText();
        tick(ada, done, 1);
        tick(ada, done, 2);
        tick(ada, done, 3);
        custom(ada, "Going", 5, today);

        JsonNode stats = read(ada, "/api/v1/stats");
        assertThat(stat(stats, "ideas")).isEqualTo(2);
        assertThat(stat(stats, "ideasDone")).isEqualTo(1);
        assertThat(stat(stats, "challengesCompleted")).isEqualTo(1);
        assertThat(stat(stats, "challengesActive")).isEqualTo(1);
        assertThat(stat(stats, "challengeDays")).isEqualTo(3);
        assertThat(stat(read(bob, "/api/v1/stats"), "ideas")).isZero();
    }

    private double stat(JsonNode stats, String key) {
        for (JsonNode s : stats.get("sections")) {
            if (s.get("area").asText().equals("INSPIRE")) {
                for (JsonNode stat : s.get("stats")) {
                    if (stat.get("key").asText().equals(key)) {
                        return stat.get("value").asDouble();
                    }
                }
            }
        }
        throw new AssertionError("no INSPIRE stat " + key);
    }
}
