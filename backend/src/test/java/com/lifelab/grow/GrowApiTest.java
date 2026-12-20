package com.lifelab.grow;

import static com.lifelab.support.AuthTestSupport.PASSWORD;
import static com.lifelab.support.AuthTestSupport.uniqueEmail;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lifelab.support.AbstractIntegrationTest;
import com.lifelab.support.AuthTestSupport;
import com.lifelab.support.AuthTestSupport.Session;
import com.lifelab.support.CapturingEmailService;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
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

class GrowApiTest extends AbstractIntegrationTest {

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

    JsonNode goal(Session s, Object... kv) throws Exception {
        Map<String, Object> b = body("title", "Run a 10k");
        b.putAll(body(kv));
        return create(s, "/api/v1/goals", b);
    }

    JsonNode milestone(Session s, JsonNode g, String title) throws Exception {
        return create(s, "/api/v1/goals/" + g.get("id").asText() + "/milestones", body("title", title));
    }

    JsonNode habit(Session s, Object... kv) throws Exception {
        Map<String, Object> b = body("name", "Stretch");
        b.putAll(body(kv));
        return create(s, "/api/v1/habits?today=" + today, b);
    }

    JsonNode mark(Session s, JsonNode h, LocalDate day) throws Exception {
        return parse(api.post("/api/v1/habits/" + h.get("id").asText() + "/logs?today=" + today, body("date", day.toString()), s.access())
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    JsonNode entry(Session s, Object... kv) throws Exception {
        Map<String, Object> b = body("kind", "REFLECTION", "content", "A quiet day");
        b.putAll(body(kv));
        return create(s, "/api/v1/journal", b);
    }

    LocalDate monday(LocalDate d) {
        return d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    // ---------- everything is private and authenticated ----------

    @Test
    void everythingNeedsASession() throws Exception {
        for (String path : List.of("/api/v1/goals", "/api/v1/habits", "/api/v1/objectives", "/api/v1/journal", "/api/v1/mood",
                "/api/v1/grow/overview")) {
            api.get(path).andExpect(status().isUnauthorized());
        }
        UUID id = UUID.randomUUID();
        for (String path : List.of("/api/v1/goals/" + id, "/api/v1/habits/" + id, "/api/v1/journal/" + id)) {
            api.get(path).andExpect(status().isUnauthorized());
        }
    }

    // ---------- goals ----------

    @Test
    void aGoalStartsActiveAtZeroAndPrivate() throws Exception {
        JsonNode g = goal(ada, "description", "Before the summer", "category", "Health", "targetDate", today.plusDays(60).toString());
        assertThat(g.get("status").asText()).isEqualTo("ACTIVE");
        assertThat(g.get("progressPercent").asInt()).isZero();
        assertThat(g.get("milestones")).isEmpty();
        assertThat(g.has("visibility")).isFalse();
        assertThat(g.get("version").asLong()).isZero();
    }

    @Test
    void goalInputIsValidated() throws Exception {
        api.post("/api/v1/goals", body("title", "   "), ada.access()).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        api.post("/api/v1/goals", body("title", "x".repeat(201)), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/goals", body("title", "Ok", "progressPercent", 101), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/goals", body("title", "Ok", "progressPercent", -1), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/goals", body("title", "Ok", "targetDate", "soon"), ada.access()).andExpect(status().isBadRequest());
    }

    @Test
    void progressFollowsTheStepsOnceThereAreAnyAndIsHandSetBefore() throws Exception {
        JsonNode g = goal(ada, "progressPercent", 40);
        String url = "/api/v1/goals/" + g.get("id").asText();
        assertThat(read(ada, url).get("progressPercent").asInt()).isEqualTo(40);

        JsonNode first = milestone(ada, g, "Run 2 km");
        milestone(ada, g, "Run 5 km");
        assertThat(read(ada, url).get("progressPercent").asInt()).isZero();

        put(ada, url + "/milestones/" + first.get("id").asText(), body("title", "Run 2 km", "done", true));
        JsonNode half = read(ada, url);
        assertThat(half.get("progressPercent").asInt()).isEqualTo(50);
        assertThat(half.get("milestones").get(0).get("done").asBoolean()).isTrue();
        assertThat(half.get("milestones").get(0).has("doneAt")).isTrue();

        // an absent "done" leaves the step as it was; false takes the tick back
        put(ada, url + "/milestones/" + first.get("id").asText(), body("title", "Run two kilometres"));
        assertThat(read(ada, url).get("milestones").get(0).get("done").asBoolean()).isTrue();
        put(ada, url + "/milestones/" + first.get("id").asText(), body("title", "Run two kilometres", "done", false));
        JsonNode back = read(ada, url);
        assertThat(back.get("milestones").get(0).get("done").asBoolean()).isFalse();
        assertThat(back.get("milestones").get(0).has("doneAt")).isFalse();
        assertThat(back.get("progressPercent").asInt()).isZero();

        // deleting the steps hands progress back to the hand-set figure
        for (JsonNode m : back.get("milestones")) {
            api.json(HttpMethod.DELETE, url + "/milestones/" + m.get("id").asText(), null, ada.access()).andExpect(status().isNoContent());
        }
        assertThat(read(ada, url).get("progressPercent").asInt()).isEqualTo(40);
    }

    @Test
    void completingTheStepsDoesNotAchieveTheGoalByItself() throws Exception {
        JsonNode g = goal(ada);
        String url = "/api/v1/goals/" + g.get("id").asText();
        JsonNode m = milestone(ada, g, "Only step");
        put(ada, url + "/milestones/" + m.get("id").asText(), body("title", "Only step", "done", true));
        JsonNode after = read(ada, url);
        assertThat(after.get("progressPercent").asInt()).isEqualTo(100);
        assertThat(after.get("status").asText()).isEqualTo("ACTIVE");
    }

    @Test
    void goalStatusesIncludeAnHonestWayToLetGo() throws Exception {
        JsonNode g = goal(ada, "progressPercent", 20);
        String url = "/api/v1/goals/" + g.get("id").asText();

        JsonNode achieved = put(ada, url + "/status", body("status", "ACHIEVED"));
        assertThat(achieved.get("achievedOn").asText()).isEqualTo(today.toString());
        assertThat(achieved.get("progressPercent").asInt()).isEqualTo(100);

        JsonNode paused = put(ada, url + "/status", body("status", "PAUSED"));
        assertThat(paused.has("achievedOn")).isFalse();
        assertThat(paused.get("progressPercent").asInt()).isEqualTo(20);

        assertThat(put(ada, url + "/status", body("status", "LET_GO")).get("status").asText()).isEqualTo("LET_GO");
        api.json(HttpMethod.PUT, url + "/status", body("status", "FAILED"), ada.access()).andExpect(status().isBadRequest());
        api.json(HttpMethod.PUT, url + "/status", body(), ada.access()).andExpect(status().isBadRequest());
    }

    @Test
    void anAchievedGoalWithoutADateIsRejectedByTheDatabase() {
        UUID owner = jdbc.queryForObject("select id from users limit 1", UUID.class);
        assertThatThrownBy(() -> jdbc.update(
                "insert into goals (id, owner_id, title, status) values (?, ?, 'x', 'ACHIEVED')", UUID.randomUUID(), owner))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update(
                "insert into goals (id, owner_id, title, status, achieved_on) values (?, ?, 'x', 'ACTIVE', current_date)", UUID.randomUUID(), owner))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void goalUpdateIsAFullReplacementThatNeedsTheVersion() throws Exception {
        JsonNode g = goal(ada, "description", "Old", "category", "Health", "targetDate", today.plusDays(5).toString());
        String url = "/api/v1/goals/" + g.get("id").asText();

        api.json(HttpMethod.PUT, url, body("title", "New"), ada.access()).andExpect(status().isBadRequest());

        JsonNode saved = put(ada, url, body("title", "New", "version", g.get("version").asLong()));
        assertThat(saved.get("title").asText()).isEqualTo("New");
        assertThat(saved.has("description")).isFalse();
        assertThat(saved.has("category")).isFalse();
        assertThat(saved.has("targetDate")).isFalse();
        assertThat(saved.get("version").asLong()).isEqualTo(g.get("version").asLong() + 1);

        api.json(HttpMethod.PUT, url, body("title", "Stale", "version", g.get("version").asLong()), ada.access())
                .andExpect(status().isConflict());
    }

    @Test
    void goalListFiltersByStatusAndPages() throws Exception {
        JsonNode a = goal(ada, "title", "A");
        goal(ada, "title", "B");
        goal(ada, "title", "C");
        put(ada, "/api/v1/goals/" + a.get("id").asText() + "/status", body("status", "ACHIEVED"));
        goal(bob, "title", "Not mine");

        assertThat(read(ada, "/api/v1/goals").get("totalItems").asInt()).isEqualTo(3);
        JsonNode active = read(ada, "/api/v1/goals?status=ACTIVE");
        assertThat(active.get("totalItems").asInt()).isEqualTo(2);
        assertThat(read(ada, "/api/v1/goals?status=ACHIEVED").get("items").get(0).get("progressPercent").asInt()).isEqualTo(100);
        JsonNode paged = read(ada, "/api/v1/goals?size=2&page=1");
        assertThat(paged.get("items")).hasSize(1);
        assertThat(paged.get("totalPages").asInt()).isEqualTo(2);
        api.get("/api/v1/goals?status=NOPE", ada.access()).andExpect(status().isBadRequest());
    }

    @Test
    void goalListCarriesStepCounts() throws Exception {
        JsonNode g = goal(ada);
        JsonNode m = milestone(ada, g, "One");
        milestone(ada, g, "Two");
        put(ada, "/api/v1/goals/" + g.get("id").asText() + "/milestones/" + m.get("id").asText(), body("title", "One", "done", true));
        JsonNode summary = read(ada, "/api/v1/goals").get("items").get(0);
        assertThat(summary.get("milestoneCount").asInt()).isEqualTo(2);
        assertThat(summary.get("milestonesDone").asInt()).isEqualTo(1);
        assertThat(summary.get("progressPercent").asInt()).isEqualTo(50);
    }

    @Test
    void aGoalCanHaveAtMostFiftySteps() throws Exception {
        JsonNode g = goal(ada);
        UUID goalId = UUID.fromString(g.get("id").asText());
        UUID owner = jdbc.queryForObject("select owner_id from goals where id = ?", UUID.class, goalId);
        for (int i = 0; i < 50; i++) {
            jdbc.update("insert into goal_milestones (id, goal_id, owner_id, position, title) values (?, ?, ?, ?, ?)",
                    UUID.randomUUID(), goalId, owner, i, "Step " + i);
        }
        api.post("/api/v1/goals/" + goalId + "/milestones", body("title", "One too many"), ada.access())
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void nobodyElseCanSeeOrTouchAGoal() throws Exception {
        JsonNode g = goal(ada);
        String url = "/api/v1/goals/" + g.get("id").asText();
        JsonNode m = milestone(ada, g, "Mine");
        api.get(url, bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, url, body("title", "Hijack", "version", 0), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, url + "/status", body("status", "ACHIEVED"), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, url, null, bob.access()).andExpect(status().isNotFound());
        api.post(url + "/milestones", body("title", "Sneaky"), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, url + "/milestones/" + m.get("id").asText(), body("title", "x"), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, url + "/milestones/" + m.get("id").asText(), null, bob.access()).andExpect(status().isNotFound());
        // a step is only reachable through its own goal
        JsonNode other = goal(ada, "title", "Another");
        api.json(HttpMethod.PUT, "/api/v1/goals/" + other.get("id").asText() + "/milestones/" + m.get("id").asText(), body("title", "x"),
                ada.access()).andExpect(status().isNotFound());
        assertThat(read(ada, url).get("title").asText()).isEqualTo("Run a 10k");
    }

    @Test
    void deletingAGoalDeletesItsStepsAndUnlinksItsObjectives() throws Exception {
        JsonNode g = goal(ada);
        String id = g.get("id").asText();
        milestone(ada, g, "Step");
        JsonNode o = create(ada, "/api/v1/objectives", body("title", "Train", "goalId", id));
        api.json(HttpMethod.DELETE, "/api/v1/goals/" + id, null, ada.access()).andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("select count(*) from goal_milestones where goal_id = ?", Integer.class, UUID.fromString(id))).isZero();
        JsonNode week = read(ada, "/api/v1/objectives?week=" + o.get("weekStart").asText());
        assertThat(week.get("items")).hasSize(1);
        assertThat(week.get("items").get(0).has("goalId")).isFalse();
    }

    // ---------- weekly objectives ----------

    @Test
    void objectivesBelongToTheWeekOfTheDayGiven() throws Exception {
        LocalDate wednesday = LocalDate.of(2031, 3, 5);
        JsonNode o = create(ada, "/api/v1/objectives", body("title", "Plan the month", "weekStart", wednesday.toString()));
        assertThat(o.get("weekStart").asText()).isEqualTo("2031-03-03");
        assertThat(o.get("done").asBoolean()).isFalse();

        JsonNode week = read(ada, "/api/v1/objectives?week=2031-03-09");
        assertThat(week.get("weekStart").asText()).isEqualTo("2031-03-03");
        assertThat(week.get("weekEnd").asText()).isEqualTo("2031-03-09");
        assertThat(week.get("total").asInt()).isEqualTo(1);
        assertThat(read(ada, "/api/v1/objectives?week=2031-03-10").get("total").asInt()).isZero();
    }

    @Test
    void theCurrentWeekIsTheDefault() throws Exception {
        create(ada, "/api/v1/objectives", body("title", "This week"));
        JsonNode week = read(ada, "/api/v1/objectives?today=" + today);
        assertThat(week.get("weekStart").asText()).isEqualTo(monday(today).toString());
        assertThat(week.get("items")).hasSize(1);
    }

    @Test
    void anObjectiveCanBeTickedLinkedToAGoalMovedAndDeleted() throws Exception {
        JsonNode g = goal(ada, "title", "Get fitter");
        JsonNode o = create(ada, "/api/v1/objectives", body("title", "Swim twice", "weekStart", "2031-03-03"));
        String url = "/api/v1/objectives/" + o.get("id").asText();

        JsonNode linked = put(ada, url, body("title", "Swim twice", "goalId", g.get("id").asText(), "done", true));
        assertThat(linked.get("done").asBoolean()).isTrue();
        assertThat(linked.get("goalTitle").asText()).isEqualTo("Get fitter");

        // an absent done is unchanged; an absent goal unlinks
        JsonNode unlinked = put(ada, url, body("title", "Swim three times"));
        assertThat(unlinked.get("done").asBoolean()).isTrue();
        assertThat(unlinked.has("goalId")).isFalse();

        JsonNode moved = put(ada, url, body("title", "Swim three times", "weekStart", "2031-03-12"));
        assertThat(moved.get("weekStart").asText()).isEqualTo("2031-03-10");

        JsonNode week = read(ada, "/api/v1/objectives?week=2031-03-10");
        assertThat(week.get("done").asInt()).isEqualTo(1);
        assertThat(week.get("total").asInt()).isEqualTo(1);

        api.json(HttpMethod.DELETE, url, null, ada.access()).andExpect(status().isNoContent());
        assertThat(read(ada, "/api/v1/objectives?week=2031-03-10").get("total").asInt()).isZero();
    }

    @Test
    void objectivesAreValidatedAndPrivate() throws Exception {
        api.post("/api/v1/objectives", body("title", " "), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/objectives", body("title", "x".repeat(201)), ada.access()).andExpect(status().isBadRequest());

        JsonNode bobsGoal = goal(bob, "title", "Bob's goal");
        api.post("/api/v1/objectives", body("title", "Borrow it", "goalId", bobsGoal.get("id").asText()), ada.access())
                .andExpect(status().isNotFound());
        api.post("/api/v1/objectives", body("title", "Nope", "goalId", UUID.randomUUID().toString()), ada.access())
                .andExpect(status().isNotFound());

        JsonNode o = create(ada, "/api/v1/objectives", body("title", "Mine", "weekStart", "2031-03-03"));
        String url = "/api/v1/objectives/" + o.get("id").asText();
        api.json(HttpMethod.PUT, url, body("title", "Hijack"), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, url, null, bob.access()).andExpect(status().isNotFound());
        assertThat(read(bob, "/api/v1/objectives?week=2031-03-03").get("total").asInt()).isZero();
    }

    @Test
    void aWeekHoldsAtMostFiftyObjectives() throws Exception {
        UUID owner = jdbc.queryForObject("select owner_id from goals where id = ?", UUID.class, UUID.fromString(goal(ada).get("id").asText()));
        for (int i = 0; i < 50; i++) {
            jdbc.update("insert into weekly_objectives (id, owner_id, week_start, title) values (?, ?, date '2031-03-03', ?)",
                    UUID.randomUUID(), owner, "Item " + i);
        }
        api.post("/api/v1/objectives", body("title", "Too many", "weekStart", "2031-03-03"), ada.access())
                .andExpect(status().isUnprocessableEntity());
        create(ada, "/api/v1/objectives", body("title", "Next week is fine", "weekStart", "2031-03-10"));
    }

    @Test
    void aWeekStartMustBeAMondayInTheDatabase() {
        UUID owner = jdbc.queryForObject("select id from users limit 1", UUID.class);
        assertThatThrownBy(() -> jdbc.update(
                "insert into weekly_objectives (id, owner_id, week_start, title) values (?, ?, date '2031-03-05', 'x')", UUID.randomUUID(), owner))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // ---------- habits ----------

    @Test
    void aHabitStartsDailyWithNothingMarked() throws Exception {
        JsonNode h = habit(ada, "description", "Ten minutes");
        assertThat(h.get("targetPerWeek").asInt()).isEqualTo(7);
        assertThat(h.get("archived").asBoolean()).isFalse();
        assertThat(h.get("doneToday").asBoolean()).isFalse();
        assertThat(h.get("weekCount").asInt()).isZero();
        assertThat(h.get("currentStreak").asInt()).isZero();
        assertThat(h.get("doneDates")).isEmpty();
    }

    @Test
    void habitInputIsValidated() throws Exception {
        api.post("/api/v1/habits", body("name", " "), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/habits", body("name", "x".repeat(121)), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/habits", body("name", "Ok", "targetPerWeek", 0), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/habits", body("name", "Ok", "targetPerWeek", 8), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/habits", body("name", "Ok", "description", "x".repeat(501)), ada.access()).andExpect(status().isBadRequest());
    }

    @Test
    void markingADayIsIdempotentAndCanBeTakenBack() throws Exception {
        JsonNode h = habit(ada);
        String url = "/api/v1/habits/" + h.get("id").asText();

        JsonNode once = mark(ada, h, today);
        JsonNode twice = mark(ada, h, today);
        assertThat(once.get("doneToday").asBoolean()).isTrue();
        assertThat(twice.get("doneDates")).hasSize(1);
        assertThat(jdbc.queryForObject("select count(*) from habit_logs where habit_id = ?", Integer.class, UUID.fromString(h.get("id").asText()))).isEqualTo(1);

        // no body at all means today
        api.json(HttpMethod.DELETE, url + "/logs/" + today + "?today=" + today, null, ada.access()).andExpect(status().isOk())
                .andExpect(jsonPath("$.doneToday").value(false));
        // taking off a day that was never marked changes nothing
        api.json(HttpMethod.DELETE, url + "/logs/" + today.minusDays(3) + "?today=" + today, null, ada.access()).andExpect(status().isOk());
        api.post(url + "/logs?today=" + today, null, ada.access()).andExpect(status().isOk()).andExpect(jsonPath("$.doneToday").value(true));
    }

    @Test
    void theStreakCountsBackFromTodayOrFromYesterdayWhileTodayIsOpen() throws Exception {
        JsonNode h = habit(ada);
        mark(ada, h, today.minusDays(1));
        mark(ada, h, today.minusDays(2));
        mark(ada, h, today.minusDays(4)); // a gap before it
        JsonNode open = read(ada, "/api/v1/habits/" + h.get("id").asText() + "?today=" + today);
        assertThat(open.get("currentStreak").asInt()).as("an unticked today does not break the streak").isEqualTo(2);

        JsonNode ticked = mark(ada, h, today);
        assertThat(ticked.get("currentStreak").asInt()).isEqualTo(3);
        assertThat(ticked.get("last30Count").asInt()).isEqualTo(4);

        // when yesterday was skipped too, the streak is simply zero: there is no penalty beyond that
        JsonNode other = habit(ada, "name", "Read");
        mark(ada, other, today.minusDays(3));
        assertThat(read(ada, "/api/v1/habits/" + other.get("id").asText() + "?today=" + today).get("currentStreak").asInt()).isZero();
    }

    @Test
    void theWeekCountRunsFromMondayToSunday() throws Exception {
        JsonNode h = habit(ada, "targetPerWeek", 3);
        LocalDate monday = monday(today);
        mark(ada, h, monday);
        mark(ada, h, monday.minusDays(1)); // last Sunday: not this week
        JsonNode summary = read(ada, "/api/v1/habits/" + h.get("id").asText() + "?today=" + today);
        assertThat(summary.get("weekCount").asInt()).isEqualTo(monday.isAfter(today) ? 0 : 1);
        assertThat(summary.get("targetPerWeek").asInt()).isEqualTo(3);
    }

    @Test
    void doneDatesCoverTheLastFourteenDays() throws Exception {
        JsonNode h = habit(ada);
        mark(ada, h, today.minusDays(13));
        mark(ada, h, today.minusDays(14));
        mark(ada, h, today);
        JsonNode list = read(ada, "/api/v1/habits?today=" + today).get(0);
        assertThat(list.get("doneDates")).hasSize(2);
        assertThat(list.get("doneDates").get(0).asText()).isEqualTo(today.minusDays(13).toString());
        assertThat(list.get("last30Count").asInt()).isEqualTo(3);
    }

    @Test
    void daysInTheFutureOrFarBackCannotBeMarked() throws Exception {
        JsonNode h = habit(ada);
        String url = "/api/v1/habits/" + h.get("id").asText() + "/logs?today=" + today;
        api.post(url, body("date", today.plusDays(2).toString()), ada.access()).andExpect(status().isUnprocessableEntity());
        api.post(url, body("date", today.minusDays(400).toString()), ada.access()).andExpect(status().isUnprocessableEntity());
        api.post(url, body("date", "someday"), ada.access()).andExpect(status().isBadRequest());
        // a user a time zone ahead of the server may already be on tomorrow
        api.post(url, body("date", today.plusDays(1).toString()), ada.access()).andExpect(status().isOk());
    }

    @Test
    void theCallersTodayMustBeCloseToTheServers() throws Exception {
        api.get("/api/v1/habits?today=" + today.plusDays(1), ada.access()).andExpect(status().isOk());
        api.get("/api/v1/habits?today=" + today.minusDays(1), ada.access()).andExpect(status().isOk());
        api.get("/api/v1/habits?today=" + today.plusDays(3), ada.access()).andExpect(status().isBadRequest());
        api.get("/api/v1/habits?today=" + today.minusDays(30), ada.access()).andExpect(status().isBadRequest());
        api.get("/api/v1/habits?today=yesterday", ada.access()).andExpect(status().isBadRequest());
    }

    @Test
    void anArchivedHabitLeavesTheListKeepsItsHistoryAndCannotBeMarked() throws Exception {
        JsonNode h = habit(ada);
        mark(ada, h, today);
        String url = "/api/v1/habits/" + h.get("id").asText();
        JsonNode archived = put(ada, url + "?today=" + today, body("name", "Stretch", "archived", true, "version", h.get("version").asLong()));
        assertThat(archived.get("archived").asBoolean()).isTrue();

        assertThat(read(ada, "/api/v1/habits?today=" + today)).isEmpty();
        JsonNode old = read(ada, "/api/v1/habits?archived=true&today=" + today);
        assertThat(old).hasSize(1);
        assertThat(old.get(0).get("doneDates")).hasSize(1);
        api.post(url + "/logs?today=" + today, body("date", today.minusDays(1).toString()), ada.access()).andExpect(status().isUnprocessableEntity());

        JsonNode restored = put(ada, url + "?today=" + today, body("name", "Stretch", "archived", false, "version", archived.get("version").asLong()));
        assertThat(restored.get("archived").asBoolean()).isFalse();
        mark(ada, restored, today.minusDays(1));
    }

    @Test
    void habitUpdateNeedsTheVersionAndKeepsWhatItIsNotGiven() throws Exception {
        JsonNode h = habit(ada, "targetPerWeek", 5, "description", "Old");
        String url = "/api/v1/habits/" + h.get("id").asText();
        api.json(HttpMethod.PUT, url, body("name", "New"), ada.access()).andExpect(status().isBadRequest());
        JsonNode saved = put(ada, url, body("name", "New", "version", h.get("version").asLong()));
        assertThat(saved.get("name").asText()).isEqualTo("New");
        assertThat(saved.get("targetPerWeek").asInt()).as("absent means unchanged").isEqualTo(5);
        assertThat(saved.has("description")).as("the description is replaced").isFalse();
        api.json(HttpMethod.PUT, url, body("name", "Stale", "version", h.get("version").asLong()), ada.access()).andExpect(status().isConflict());
    }

    @Test
    void nobodyElseCanSeeOrMarkAHabit() throws Exception {
        JsonNode h = habit(ada);
        String url = "/api/v1/habits/" + h.get("id").asText();
        api.get(url, bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, url, body("name", "x", "version", 0), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, url, null, bob.access()).andExpect(status().isNotFound());
        api.post(url + "/logs", body(), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, url + "/logs/" + today, null, bob.access()).andExpect(status().isNotFound());
        assertThat(read(bob, "/api/v1/habits")).isEmpty();
    }

    @Test
    void deletingAHabitDeletesItsMarks() throws Exception {
        JsonNode h = habit(ada);
        mark(ada, h, today);
        api.json(HttpMethod.DELETE, "/api/v1/habits/" + h.get("id").asText(), null, ada.access()).andExpect(status().isNoContent());
        assertThat(jdbc.queryForObject("select count(*) from habit_logs where habit_id = ?", Integer.class, UUID.fromString(h.get("id").asText()))).isZero();
    }

    @Test
    void aHabitIsMarkedOnceADayEvenByDirectSql() {
        UUID owner = jdbc.queryForObject("select id from users limit 1", UUID.class);
        UUID habit = UUID.randomUUID();
        jdbc.update("insert into habits (id, owner_id, name) values (?, ?, 'x')", habit, owner);
        jdbc.update("insert into habit_logs (id, habit_id, owner_id, log_date) values (?, ?, ?, current_date)", UUID.randomUUID(), habit, owner);
        assertThatThrownBy(() -> jdbc.update("insert into habit_logs (id, habit_id, owner_id, log_date) values (?, ?, ?, current_date)",
                UUID.randomUUID(), habit, owner)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("insert into habits (id, owner_id, name, target_per_week) values (?, ?, 'y', 9)", UUID.randomUUID(), owner))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // ---------- journal ----------

    @Test
    void anEntryDefaultsToTodayAndIsPrivate() throws Exception {
        JsonNode e = entry(ada, "title", "  Evening  ", "content", "  Slow walk, good tea.  ");
        assertThat(e.get("title").asText()).isEqualTo("Evening");
        assertThat(e.get("content").asText()).isEqualTo("Slow walk, good tea.");
        assertThat(e.get("entryDate").asText()).isEqualTo(today.toString());
        assertThat(e.has("minutes")).isFalse();
        assertThat(e.has("visibility")).isFalse();
    }

    @Test
    void journalInputIsValidated() throws Exception {
        api.post("/api/v1/journal", body("kind", "REFLECTION", "content", "  "), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/journal", body("content", "No kind"), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/journal", body("kind", "DIARY", "content", "x"), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/journal", body("kind", "REFLECTION", "content", "x".repeat(20_001)), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/journal", body("kind", "REFLECTION", "content", "x", "title", "t".repeat(201)), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/journal", body("kind", "ACTIVITY", "content", "x", "minutes", 0), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/journal", body("kind", "ACTIVITY", "content", "x", "minutes", 1441), ada.access()).andExpect(status().isBadRequest());
        api.post("/api/v1/journal", body("kind", "REFLECTION", "content", "x", "entryDate", today.plusDays(2).toString()), ada.access())
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void minutesOnlyBelongToAnActivity() throws Exception {
        JsonNode activity = entry(ada, "kind", "ACTIVITY", "content", "Online course, week 2", "minutes", 45);
        assertThat(activity.get("minutes").asInt()).isEqualTo(45);
        JsonNode reflection = entry(ada, "kind", "REFLECTION", "minutes", 45);
        assertThat(reflection.has("minutes")).isFalse();

        // changing an activity into another kind drops the time
        JsonNode changed = put(ada, "/api/v1/journal/" + activity.get("id").asText(),
                body("kind", "ACHIEVEMENT", "content", "Finished week 2", "minutes", 45, "version", activity.get("version").asLong()));
        assertThat(changed.get("kind").asText()).isEqualTo("ACHIEVEMENT");
        assertThat(changed.has("minutes")).isFalse();
    }

    @Test
    void theDatabaseRefusesMinutesOnAnythingButAnActivity() {
        UUID owner = jdbc.queryForObject("select id from users limit 1", UUID.class);
        assertThatThrownBy(() -> jdbc.update(
                "insert into journal_entries (id, owner_id, kind, content, entry_date, minutes) values (?, ?, 'GRATITUDE', 'x', current_date, 5)",
                UUID.randomUUID(), owner)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void entryUpdateIsAFullReplacementThatNeedsTheVersion() throws Exception {
        JsonNode e = entry(ada, "title", "Old", "content", "First draft", "entryDate", today.minusDays(2).toString());
        String url = "/api/v1/journal/" + e.get("id").asText();
        api.json(HttpMethod.PUT, url, body("kind", "REFLECTION", "content", "Second"), ada.access()).andExpect(status().isBadRequest());

        JsonNode saved = put(ada, url, body("kind", "GRATITUDE", "content", "Thankful for tea", "version", e.get("version").asLong()));
        assertThat(saved.get("kind").asText()).isEqualTo("GRATITUDE");
        assertThat(saved.has("title")).as("an absent title is cleared").isFalse();
        assertThat(saved.get("entryDate").asText()).as("an absent date is unchanged").isEqualTo(today.minusDays(2).toString());
        assertThat(saved.get("version").asLong()).isEqualTo(e.get("version").asLong() + 1);

        api.json(HttpMethod.PUT, url, body("kind", "GRATITUDE", "content", "Stale", "version", e.get("version").asLong()), ada.access())
                .andExpect(status().isConflict());
        JsonNode moved = put(ada, url, body("kind", "GRATITUDE", "content", "Thankful for tea", "entryDate", today.minusDays(5).toString(),
                "version", saved.get("version").asLong()));
        assertThat(moved.get("entryDate").asText()).isEqualTo(today.minusDays(5).toString());
    }

    @Test
    void theJournalFiltersSearchesAndListsNewestDayFirst() throws Exception {
        entry(ada, "kind", "GRATITUDE", "content", "Grateful for the sun", "entryDate", today.minusDays(10).toString());
        entry(ada, "kind", "REFLECTION", "title", "On patience", "content", "Slow is fine", "entryDate", today.minusDays(1).toString());
        entry(ada, "kind", "ACHIEVEMENT", "content", "Finished the report: 100% done", "entryDate", today.toString());
        entry(ada, "kind", "ACTIVITY", "content", "Language practice", "minutes", 20, "entryDate", today.minusDays(3).toString());
        entry(bob, "kind", "GRATITUDE", "content", "Bob's private sun");

        JsonNode all = read(ada, "/api/v1/journal");
        assertThat(all.get("totalItems").asInt()).isEqualTo(4);
        assertThat(all.get("items").get(0).get("kind").asText()).isEqualTo("ACHIEVEMENT");
        assertThat(all.get("items").get(3).get("kind").asText()).isEqualTo("GRATITUDE");

        assertThat(read(ada, "/api/v1/journal?kind=GRATITUDE").get("totalItems").asInt()).isEqualTo(1);
        assertThat(read(ada, "/api/v1/journal?q=SUN").get("items")).hasSize(1);
        assertThat(read(ada, "/api/v1/journal?q=patience").get("items")).hasSize(1);
        assertThat(read(ada, "/api/v1/journal?q=%").get("totalItems").asInt()).as("% is literal").isEqualTo(1);
        assertThat(read(ada, "/api/v1/journal?q=nothing-like-this").get("items")).isEmpty();
        JsonNode recent = read(ada, "/api/v1/journal?from=" + today.minusDays(3) + "&to=" + today);
        assertThat(recent.get("totalItems").asInt()).isEqualTo(3);
        assertThat(read(ada, "/api/v1/journal?size=2&page=1").get("items")).hasSize(2);
        api.get("/api/v1/journal?kind=DIARY", ada.access()).andExpect(status().isBadRequest());
    }

    @Test
    void nobodyElseCanReadAnEntry() throws Exception {
        JsonNode e = entry(ada, "content", "Only for me");
        String url = "/api/v1/journal/" + e.get("id").asText();
        api.get(url, bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.PUT, url, body("kind", "REFLECTION", "content", "x", "version", 0), bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, url, null, bob.access()).andExpect(status().isNotFound());
        assertThat(read(bob, "/api/v1/journal?q=only").get("items")).isEmpty();
        // not even a signed-out reader
        api.get(url).andExpect(status().isUnauthorized());

        api.json(HttpMethod.DELETE, url, null, ada.access()).andExpect(status().isNoContent());
        api.get(url, ada.access()).andExpect(status().isNotFound());
    }

    // ---------- mood ----------

    @Test
    void aCheckInIsOnePerDayAndSavingAgainReplacesIt() throws Exception {
        String url = "/api/v1/mood/" + today;
        JsonNode first = put(ada, url, body("mood", 4, "energy", 3, "note", "  Good morning  "));
        assertThat(first.get("date").asText()).isEqualTo(today.toString());
        assertThat(first.get("mood").asInt()).isEqualTo(4);
        assertThat(first.get("energy").asInt()).isEqualTo(3);
        assertThat(first.get("note").asText()).isEqualTo("Good morning");

        JsonNode second = put(ada, url, body("mood", 2));
        assertThat(second.get("mood").asInt()).isEqualTo(2);
        assertThat(second.has("energy")).as("the check-in is replaced as a whole").isFalse();
        assertThat(second.has("note")).isFalse();
        assertThat(read(ada, "/api/v1/mood?today=" + today)).hasSize(1);
    }

    @Test
    void checkInInputIsValidated() throws Exception {
        String url = "/api/v1/mood/" + today;
        api.json(HttpMethod.PUT, url, body(), ada.access()).andExpect(status().isBadRequest());
        api.json(HttpMethod.PUT, url, body("mood", 0), ada.access()).andExpect(status().isBadRequest());
        api.json(HttpMethod.PUT, url, body("mood", 6), ada.access()).andExpect(status().isBadRequest());
        api.json(HttpMethod.PUT, url, body("mood", 3, "energy", 6), ada.access()).andExpect(status().isBadRequest());
        api.json(HttpMethod.PUT, url, body("mood", 3, "note", "x".repeat(2_001)), ada.access()).andExpect(status().isBadRequest());
        api.json(HttpMethod.PUT, "/api/v1/mood/" + today.plusDays(2), body("mood", 3), ada.access()).andExpect(status().isUnprocessableEntity());
        api.json(HttpMethod.PUT, "/api/v1/mood/not-a-date", body("mood", 3), ada.access()).andExpect(status().isBadRequest());
    }

    @Test
    void theMoodRangeIsOldestFirstAndBounded() throws Exception {
        put(ada, "/api/v1/mood/" + today, body("mood", 5));
        put(ada, "/api/v1/mood/" + today.minusDays(2), body("mood", 3));
        put(ada, "/api/v1/mood/" + today.minusDays(40), body("mood", 1));
        put(bob, "/api/v1/mood/" + today, body("mood", 1, "note", "Bob's"));

        JsonNode recent = read(ada, "/api/v1/mood?today=" + today);
        assertThat(recent).hasSize(2);
        assertThat(recent.get(0).get("mood").asInt()).isEqualTo(3);
        assertThat(recent.get(1).get("mood").asInt()).isEqualTo(5);

        JsonNode wide = read(ada, "/api/v1/mood?from=" + today.minusDays(60) + "&to=" + today);
        assertThat(wide).hasSize(3);
        assertThat(wide.get(0).get("mood").asInt()).isEqualTo(1);

        api.get("/api/v1/mood?from=" + today + "&to=" + today.minusDays(1), ada.access()).andExpect(status().isBadRequest());
        api.get("/api/v1/mood?from=" + today.minusDays(400) + "&to=" + today, ada.access()).andExpect(status().isBadRequest());
        api.get("/api/v1/mood?from=" + today.minusDays(365) + "&to=" + today, ada.access()).andExpect(status().isOk());
    }

    @Test
    void aCheckInCanBeDeletedButOnlyByItsOwner() throws Exception {
        String url = "/api/v1/mood/" + today;
        put(ada, url, body("mood", 4));
        api.json(HttpMethod.DELETE, url, null, bob.access()).andExpect(status().isNotFound());
        api.json(HttpMethod.DELETE, url, null, ada.access()).andExpect(status().isNoContent());
        api.json(HttpMethod.DELETE, url, null, ada.access()).andExpect(status().isNotFound());
        assertThat(read(ada, "/api/v1/mood?today=" + today)).isEmpty();
    }

    @Test
    void theDatabaseKeepsTheScaleAndOneCheckInPerDay() {
        UUID owner = jdbc.queryForObject("select id from users limit 1", UUID.class);
        assertThatThrownBy(() -> jdbc.update("insert into mood_entries (id, owner_id, entry_date, mood) values (?, ?, current_date, 9)",
                UUID.randomUUID(), owner)).isInstanceOf(DataIntegrityViolationException.class);
        jdbc.update("insert into mood_entries (id, owner_id, entry_date, mood) values (?, ?, current_date, 3)", UUID.randomUUID(), owner);
        assertThatThrownBy(() -> jdbc.update("insert into mood_entries (id, owner_id, entry_date, mood) values (?, ?, current_date, 4)",
                UUID.randomUUID(), owner)).isInstanceOf(DataIntegrityViolationException.class);
    }

    // ---------- overview ----------

    @Test
    void anEmptyOverviewIsAllZeros() throws Exception {
        JsonNode o = read(ada, "/api/v1/grow/overview?today=" + today);
        assertThat(o.get("activeGoals").asInt()).isZero();
        assertThat(o.get("achievedThisYear").asInt()).isZero();
        assertThat(o.get("topGoals")).isEmpty();
        assertThat(o.get("activeHabits").asInt()).isZero();
        assertThat(o.get("habitsDoneToday").asInt()).isZero();
        assertThat(o.get("weekObjectivesTotal").asInt()).isZero();
        assertThat(o.has("todayMood")).isFalse();
        assertThat(o.has("moodAverage30")).isFalse();
        assertThat(o.get("recentMood")).isEmpty();
        for (String kind : List.of("REFLECTION", "GRATITUDE", "ACHIEVEMENT", "ACTIVITY")) {
            assertThat(o.get("entriesThisMonth").get(kind).asInt()).as(kind).isZero();
        }
    }

    @Test
    void theOverviewSummarisesEverythingForTheUserOnly() throws Exception {
        JsonNode g1 = goal(ada, "title", "Goal 1");
        goal(ada, "title", "Goal 2");
        JsonNode g3 = goal(ada, "title", "Goal 3");
        goal(ada, "title", "Goal 4");
        put(ada, "/api/v1/goals/" + g3.get("id").asText() + "/status", body("status", "ACHIEVED"));
        put(ada, "/api/v1/goals/" + g1.get("id").asText() + "/status", body("status", "PAUSED"));

        JsonNode h1 = habit(ada, "name", "Stretch");
        JsonNode h2 = habit(ada, "name", "Read");
        JsonNode retired = habit(ada, "name", "Old one");
        mark(ada, h1, today);
        mark(ada, h2, today.minusDays(1));
        mark(ada, retired, today);
        put(ada, "/api/v1/habits/" + retired.get("id").asText() + "?today=" + today,
                body("name", "Old one", "archived", true, "version", retired.get("version").asLong()));

        create(ada, "/api/v1/objectives", body("title", "One", "done", true, "weekStart", monday(today).toString()));
        create(ada, "/api/v1/objectives", body("title", "Two", "weekStart", monday(today).toString()));

        put(ada, "/api/v1/mood/" + today, body("mood", 4));
        put(ada, "/api/v1/mood/" + today.minusDays(1), body("mood", 3));
        put(ada, "/api/v1/mood/" + today.minusDays(20), body("mood", 2));
        entry(ada, "kind", "GRATITUDE", "content", "Tea");
        entry(ada, "kind", "GRATITUDE", "content", "Sun");
        entry(ada, "kind", "ACTIVITY", "content", "Course", "minutes", 30);

        goal(bob);
        habit(bob);
        put(bob, "/api/v1/mood/" + today, body("mood", 1));

        JsonNode o = read(ada, "/api/v1/grow/overview?today=" + today);
        assertThat(o.get("activeGoals").asInt()).isEqualTo(2);
        assertThat(o.get("achievedThisYear").asInt()).isEqualTo(1);
        assertThat(o.get("topGoals")).hasSize(2);
        assertThat(o.get("activeHabits").asInt()).isEqualTo(2);
        assertThat(o.get("habitsDoneToday").asInt()).as("archived habits are not counted").isEqualTo(1);
        assertThat(o.get("weekObjectivesDone").asInt()).isEqualTo(1);
        assertThat(o.get("weekObjectivesTotal").asInt()).isEqualTo(2);
        assertThat(o.get("todayMood").get("mood").asInt()).isEqualTo(4);
        assertThat(o.get("moodAverage30").asDouble()).isEqualTo(3.0);
        assertThat(o.get("recentMood")).hasSize(2);
        assertThat(o.get("entriesThisMonth").get("GRATITUDE").asInt()).isEqualTo(2);
        assertThat(o.get("entriesThisMonth").get("ACTIVITY").asInt()).isEqualTo(1);
        assertThat(o.get("entriesThisMonth").get("REFLECTION").asInt()).isZero();
    }

    // ---------- account deletion ----------

    @Test
    void deletingTheAccountRemovesEverythingInGrow() throws Exception {
        String email = uniqueEmail();
        Session doomed = api.signUp(emails, email, "Doomed Grower");
        UUID userId = jdbc.queryForObject("select id from users where email = ?", UUID.class, email);
        JsonNode g = goal(doomed);
        milestone(doomed, g, "Step");
        create(doomed, "/api/v1/objectives", body("title", "Week thing"));
        JsonNode h = habit(doomed);
        mark(doomed, h, today);
        entry(doomed, "content", "Private thoughts");
        put(doomed, "/api/v1/mood/" + today, body("mood", 3, "note", "Private"));
        JsonNode survivor = goal(ada, "title", "Survivor");

        api.json(HttpMethod.DELETE, "/api/v1/users/me", Map.of("password", PASSWORD), doomed.access()).andExpect(status().isNoContent());

        for (String t : List.of("goals", "goal_milestones", "weekly_objectives", "habits", "habit_logs", "journal_entries", "mood_entries")) {
            assertThat(jdbc.queryForObject("select count(*) from " + t + " where owner_id = ?", Integer.class, userId)).as(t).isZero();
        }
        api.get("/api/v1/goals/" + g.get("id").asText(), ada.access()).andExpect(status().isNotFound());
        assertThat(read(ada, "/api/v1/goals/" + survivor.get("id").asText()).get("title").asText()).isEqualTo("Survivor");
    }
}
